package ru.maisonparfums.order;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;
import ru.maisonparfums.inventory.Batch;
import ru.maisonparfums.inventory.BatchRepository;
import ru.maisonparfums.perfume.Perfume;
import ru.maisonparfums.perfume.PerfumeRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final Set<Map.Entry<Order.Status, Order.Status>> ALLOWED_TRANSITIONS = Set.of(
            Map.entry(Order.Status.NEW, Order.Status.CONFIRMED),
            Map.entry(Order.Status.NEW, Order.Status.CANCELLED),
            Map.entry(Order.Status.CONFIRMED, Order.Status.COMPLETED),
            Map.entry(Order.Status.CONFIRMED, Order.Status.CANCELLED));

    private final OrderRepository orderRepository;
    private final BatchRepository batchRepository;
    private final PerfumeRepository perfumeRepository;
    private final OrderBatchAllocationRepository allocationRepository;

    public OrderService(OrderRepository orderRepository, BatchRepository batchRepository,
                        PerfumeRepository perfumeRepository, OrderBatchAllocationRepository allocationRepository) {
        this.orderRepository = orderRepository;
        this.batchRepository = batchRepository;
        this.perfumeRepository = perfumeRepository;
        this.allocationRepository = allocationRepository;
    }

    /**
     * Создание заказа с FEFO-списанием в одной транзакции.
     * При недостатке остатка хотя бы по одной позиции транзакция откатывается целиком.
     */
    @Transactional
    public OrderDto create(Long userId, OrderCreateRequest request) {
        Order order = new Order(userId);
        BigDecimal total = BigDecimal.ZERO;
        List<PendingAllocation> allocations = new ArrayList<>();

        for (OrderCreateRequest.Item item : request.items()) {
            Long perfumeId = item.perfumeId();
            Perfume perfume = perfumeRepository.findById(perfumeId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.PERFUME_NOT_FOUND));

            BigDecimal unitPrice = perfume.getShopPrice();
            if (unitPrice == null) throw new BusinessException(ErrorCode.PRICE_UNAVAILABLE);

            // 1. Блокируем партии (SELECT ... FOR UPDATE), отсортированные по FEFO (expiresAt ASC, id ASC).
            List<Batch> batches = batchRepository.findAvailableForUpdate(perfumeId);
            // 2. Оставляем только не просроченные партии.
            List<Batch> fresh = batches.stream()
                    .filter(b -> !b.getExpiresAt().isBefore(LocalDate.now()))
                    .toList();
            // 3. Проверяем суммарный доступный остаток позиции.
            int available = fresh.stream().mapToInt(Batch::getQuantityAvailable).sum();
            if (available < item.quantity()) {
                boolean hasExpiredOnly = batches.stream()
                        .anyMatch(b -> b.getQuantityAvailable() > 0 && b.getExpiresAt().isBefore(LocalDate.now()));
                if (hasExpiredOnly && available == 0) {
                    throw new BusinessException(ErrorCode.STOCK_EXPIRED);
                }
                throw new BusinessException(ErrorCode.STOCK_INSUFFICIENT);
            }
            // 4. Списываем с самых ранних партий (FEFO).
            int remaining = item.quantity();
            for (Batch batch : fresh) {
                if (remaining == 0) {
                    break;
                }
                int take = Math.min(batch.getQuantityAvailable(), remaining);
                batch.reduceAvailable(take);
                if (take > 0) allocations.add(new PendingAllocation(batch.getId(), perfumeId, take));
                remaining -= take;
            }
            order.addItem(new OrderItem(perfumeId, item.quantity(), unitPrice));
            total = total.add(unitPrice.multiply(BigDecimal.valueOf(item.quantity())));
        }

        order.setTotalAmount(total);
        orderRepository.saveAndFlush(order);
        allocationRepository.saveAll(allocations.stream()
                .map(a -> new OrderBatchAllocation(order.getId(), a.batchId(), a.perfumeId(), a.quantity()))
                .toList());
        return toDto(order, loadPerfumes(order));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> list(Long userId, boolean isManagerOrAdmin, String statusParam) {
        List<Order> orders;
        if (isManagerOrAdmin) {
            if (statusParam != null && !statusParam.isBlank()) {
                orders = orderRepository.findByStatusOrderByCreatedAtDesc(parseStatus(statusParam));
            } else {
                orders = orderRepository.findAllByOrderByCreatedAtDesc();
            }
        } else {
            orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }
        Map<Long, Perfume> perfumes = loadPerfumes(orders);
        return orders.stream().map(o -> toDto(o, perfumes)).toList();
    }

    @Transactional(readOnly = true)
    public OrderDto detail(Long userId, boolean isManagerOrAdmin, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Заказ не найден"));
        if (!isManagerOrAdmin && !order.getUserId().equals(userId)) {
            // Не раскрываем существование чужого заказа.
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return toDto(order, loadPerfumes(order));
    }

    @Transactional
    public OrderDto changeStatus(Long orderId, OrderStatusRequest request) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Заказ не найден"));
        Order.Status target = parseStatus(request.status());
        if (!ALLOWED_TRANSITIONS.contains(Map.entry(order.getStatus(), target))) {
            throw new BusinessException(ErrorCode.ORDER_INVALID_STATUS);
        }
        if (target == Order.Status.CANCELLED) {
            List<OrderBatchAllocation> allocations = allocationRepository.findByOrderId(orderId);
            int allocated = allocations.stream().mapToInt(OrderBatchAllocation::getQuantity).sum();
            int ordered = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
            if (allocated != ordered) {
                throw new BusinessException(ErrorCode.STOCK_RESTORE_UNAVAILABLE);
            }
            Instant restoredAt = Instant.now();
            for (OrderBatchAllocation allocation : allocations) {
                Batch batch = batchRepository.findByIdForUpdate(allocation.getBatchId())
                        .orElseThrow(() -> new BusinessException(ErrorCode.STOCK_RESTORE_UNAVAILABLE));
                batch.restoreAvailable(allocation.getQuantity());
                allocation.markRestored(restoredAt);
            }
        }
        order.setStatus(target);
        return toDto(orderRepository.save(order), loadPerfumes(order));
    }

    private Order.Status parseStatus(String raw) {
        try {
            return Order.Status.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessException(ErrorCode.ORDER_INVALID_STATUS);
        }
    }

    private Map<Long, Perfume> loadPerfumes(Order order) {
        return loadPerfumes(List.of(order));
    }

    private Map<Long, Perfume> loadPerfumes(List<Order> orders) {
        List<Long> ids = orders.stream()
                .flatMap(o -> o.getItems().stream())
                .map(OrderItem::getPerfumeId).distinct().toList();
        return perfumeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Perfume::getId, Function.identity()));
    }

    private OrderDto toDto(Order order, Map<Long, Perfume> perfumes) {
        List<OrderDto.ItemDto> items = order.getItems().stream().map(i -> {
            Perfume p = perfumes.get(i.getPerfumeId());
            return new OrderDto.ItemDto(i.getPerfumeId(), p != null ? p.getName() : null,
                    p != null ? p.getBrand() : null, i.getQuantity(), i.getUnitPrice());
        }).toList();
        return new OrderDto(order.getId(), order.getStatus().name(), order.getTotalAmount(),
                order.getCreatedAt(), items);
    }

    private record PendingAllocation(Long batchId, Long perfumeId, int quantity) { }
}
