package ru.maisonparfums.inventory;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StockService {

    private final BatchRepository batchRepository;

    public StockService(BatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    /** Статистика остатков по всем ароматам: perfumeId -> (сумма остатка, ближайший срок годности). */
    public Map<Long, StockStats> stockStatsByPerfume() {
        return collect(batchRepository.findStockStats(LocalDate.now()));
    }

    public Map<Long, StockStats> stockStatsByPerfume(List<Long> ids) {
        return collect(batchRepository.findSelectedStockStats(ids, LocalDate.now()));
    }

    private Map<Long, StockStats> collect(List<Object[]> rows) {
        Map<Long, StockStats> result = new HashMap<>();
        for (Object[] row : rows) {
            Long perfumeId = (Long) row[0];
            long available = ((Number) row[1]).longValue();
            LocalDate nearest = (LocalDate) row[2];
            result.put(perfumeId, new StockStats(available, available > 0 ? nearest : null));
        }
        return result;
    }

    public StockStats statsFor(Long perfumeId) {
        return stockStatsByPerfume(List.of(perfumeId)).getOrDefault(perfumeId, new StockStats(0, null));
    }

    public boolean isStopListed(StockStats stats) {
        return stats == null || stats.availableQuantity() <= 0;
    }

    public List<Batch> findExpiring(int days) {
        LocalDate today = LocalDate.now();
        return batchRepository.findExpiring(today, today.plusDays(days));
    }

    public List<Batch> findAllBatches() {
        return batchRepository.findAllWithDelivery();
    }
}
