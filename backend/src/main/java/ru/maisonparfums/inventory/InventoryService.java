package ru.maisonparfums.inventory;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;
import ru.maisonparfums.perfume.Perfume;
import ru.maisonparfums.perfume.PerfumeRepository;
import ru.maisonparfums.order.Order;
import ru.maisonparfums.order.OrderRepository;
import ru.maisonparfums.order.OrderBatchAllocation;
import ru.maisonparfums.order.OrderBatchAllocationRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    private final DeliveryRepository deliveryRepository;
    private final SupplierRepository supplierRepository;
    private final BatchRepository batchRepository;
    private final PerfumeRepository perfumeRepository;
    private final StockService stockService;
    private final OrderRepository orderRepository;
    private final OrderBatchAllocationRepository allocationRepository;

    public InventoryService(DeliveryRepository deliveryRepository, SupplierRepository supplierRepository,
                            BatchRepository batchRepository, PerfumeRepository perfumeRepository,
                            StockService stockService, OrderRepository orderRepository,
                            OrderBatchAllocationRepository allocationRepository) {
        this.deliveryRepository = deliveryRepository;
        this.supplierRepository = supplierRepository;
        this.batchRepository = batchRepository;
        this.perfumeRepository = perfumeRepository;
        this.stockService = stockService;
        this.orderRepository = orderRepository;
        this.allocationRepository = allocationRepository;
    }

    @Transactional
    public DeliveryResponse createDelivery(DeliveryRequest request) {
        Supplier supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Поставщик не найден"));
        if (deliveryRepository.existsByDeliveryNumber(request.deliveryNumber())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Поставка с таким номером уже существует");
        }

        Delivery delivery = new Delivery(supplier, request.deliveryNumber(), request.deliveredAt());
        List<DeliveryResponse.ItemDto> itemDtos = new ArrayList<>();
        for (DeliveryRequest.Item item : request.items()) {
            if (!perfumeRepository.existsById(item.perfumeId())) {
                throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
            }
            DeliveryItem deliveryItem = new DeliveryItem(item.perfumeId(), item.quantity(), item.unitCost());
            delivery.addItem(deliveryItem);
            // expiresAt = deliveredAt + shelfLifeDays; quantityAvailable = quantityReceived
            Batch batch = new Batch(deliveryItem, item.perfumeId(), item.quantity(),
                    request.deliveredAt().plusDays(item.shelfLifeDays()));
            deliveryRepository.save(delivery);
            batchRepository.save(batch);
            itemDtos.add(new DeliveryResponse.ItemDto(item.perfumeId(), item.quantity(),
                    item.unitCost(), batch.getId(), batch.getExpiresAt()));
        }
        return new DeliveryResponse(delivery.getId(), delivery.getDeliveryNumber(),
                delivery.getDeliveredAt(), supplier.getName(), itemDtos);
    }

    @Transactional(readOnly = true)
    public List<InventoryItemDto> inventory() {
        Map<Long, StockStats> stats = stockService.stockStatsByPerfume();
        Map<Long, Long> batchCounts = batchRepository.findAll().stream()
                .filter(b -> b.getQuantityAvailable() > 0 && !b.getExpiresAt().isBefore(LocalDate.now()))
                .collect(Collectors.groupingBy(Batch::getPerfumeId, Collectors.counting()));
        return perfumeRepository.findAll(Sort.by("name")).stream().map(p -> {
            StockStats s = stats.getOrDefault(p.getId(), new StockStats(0, null));
            return new InventoryItemDto(p.getId(), p.getName(), p.getBrand(), s.availableQuantity(),
                    stockService.isStopListed(s), s.nearestExpiration(),
                    batchCounts.getOrDefault(p.getId(), 0L).intValue());
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryMovementDto> movements(int requestedLimit) {
        int limit = Math.min(Math.max(requestedLimit, 1), 200);
        Map<Long, Perfume> perfumes = perfumeRepository.findAll().stream()
                .collect(Collectors.toMap(Perfume::getId, Function.identity()));
        List<InventoryMovementDto> movements = new ArrayList<>();
        for (Delivery delivery : deliveryRepository.findAll()) {
            delivery.getItems().forEach(item -> {
                Perfume perfume = perfumes.get(item.getPerfumeId());
                movements.add(new InventoryMovementDto("DELIVERY", delivery.getDeliveryNumber(),
                        item.getPerfumeId(), perfume != null ? perfume.getName() : null,
                        perfume != null ? perfume.getBrand() : null, item.getQuantity(),
                        delivery.getDeliveredAt().atStartOfDay().toInstant(ZoneOffset.UTC)));
            });
        }
        for (Order order : orderRepository.findAll()) {
            order.getItems().forEach(item -> {
                Perfume perfume = perfumes.get(item.getPerfumeId());
                movements.add(new InventoryMovementDto("ORDER", "Заказ №" + order.getId(),
                        item.getPerfumeId(), perfume != null ? perfume.getName() : null,
                        perfume != null ? perfume.getBrand() : null, -item.getQuantity(),
                        order.getCreatedAt()));
            });
        }
        for (OrderBatchAllocation allocation : allocationRepository.findAll()) {
            if (allocation.getRestoredAt() == null) continue;
            Perfume perfume = perfumes.get(allocation.getPerfumeId());
            movements.add(new InventoryMovementDto("RESTOCK", "Отмена заказа №" + allocation.getOrderId(),
                    allocation.getPerfumeId(), perfume != null ? perfume.getName() : null,
                    perfume != null ? perfume.getBrand() : null, allocation.getQuantity(),
                    allocation.getRestoredAt()));
        }
        return movements.stream().sorted(Comparator.comparing(InventoryMovementDto::happenedAt).reversed())
                .limit(limit).toList();
    }

    @Transactional(readOnly = true)
    public List<ExpiringBatchDto> batches() {
        return describeBatches(stockService.findAllBatches());
    }

    @Transactional(readOnly = true)
    public List<ExpiringBatchDto> expiring(int days) {
        return describeBatches(stockService.findExpiring(days));
    }

    private List<ExpiringBatchDto> describeBatches(List<Batch> batches) {
        Map<Long, Perfume> perfumes = perfumeRepository.findAll().stream()
                .collect(Collectors.toMap(Perfume::getId, Function.identity()));
        return batches.stream()
                .map(b -> {
                    Perfume p = perfumes.get(b.getPerfumeId());
                    return ExpiringBatchDto.of(b, p != null ? p.getName() : null, p != null ? p.getBrand() : null);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StopListItemDto> stopList() {
        Map<Long, StockStats> stats = stockService.stockStatsByPerfume();
        return perfumeRepository.findAll(Sort.by("name")).stream()
                .filter(p -> stockService.isStopListed(stats.getOrDefault(p.getId(), new StockStats(0, null))))
                .map(p -> new StopListItemDto(p.getId(), p.getName(), p.getBrand(),
                        stats.getOrDefault(p.getId(), new StockStats(0, null)).availableQuantity()))
                .toList();
    }
}
