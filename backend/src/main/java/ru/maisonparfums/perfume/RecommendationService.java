package ru.maisonparfums.perfume;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.inventory.Batch;
import ru.maisonparfums.inventory.StockService;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private final StockService stockService;
    private final PerfumeRepository perfumeRepository;

    public RecommendationService(StockService stockService, PerfumeRepository perfumeRepository) {
        this.stockService = stockService;
        this.perfumeRepository = perfumeRepository;
    }

    /**
     * Горячие предложения: есть доступный остаток, ближайший срок годности не истёк.
     * Приоритет: 100 / max(daysUntilExpiration, 1) + min(availableQuantity, 20).
     */
    @Transactional(readOnly = true)
    public List<HotRecommendationDto> hot() {
        LocalDate today = LocalDate.now();
        Map<Long, Perfume> perfumes = perfumeRepository.findAll().stream()
                .collect(Collectors.toMap(Perfume::getId, p -> p));

        return stockService.findAllBatches().stream()
                .filter(b -> b.getQuantityAvailable() > 0 && !b.getExpiresAt().isBefore(today))
                .collect(Collectors.groupingBy(Batch::getPerfumeId))
                .entrySet().stream()
                .map(e -> {
                    List<Batch> batches = e.getValue();
                    Batch nearest = batches.stream()
                            .min(Comparator.comparing(Batch::getExpiresAt)).orElseThrow();
                    long days = ChronoUnit.DAYS.between(today, nearest.getExpiresAt());
                    long available = batches.stream().mapToLong(Batch::getQuantityAvailable).sum();
                    double priority = 100.0 / Math.max(days, 1) + Math.min(available, 20);
                    Perfume p = perfumes.get(e.getKey());
                    String reason = days == 0 ? "Срок партии истекает сегодня"
                            : "Срок партии истекает через " + days + " " + dayWord(days);
                    return new HotRecommendationDto(e.getKey(), p != null ? p.getName() : null,
                            p != null ? p.getBrand() : null, Math.round(priority * 10.0) / 10.0, reason);
                })
                .sorted(Comparator.comparingDouble(HotRecommendationDto::priority).reversed())
                .toList();
    }

    private String dayWord(long days) {
        long mod10 = days % 10;
        long mod100 = days % 100;
        if (mod10 == 1 && mod100 != 11) return "день";
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) return "дня";
        return "дней";
    }
}
