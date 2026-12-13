package ru.maisonparfums.favorite;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;
import ru.maisonparfums.inventory.StockStats;
import ru.maisonparfums.inventory.StockService;
import ru.maisonparfums.perfume.Perfume;
import ru.maisonparfums.perfume.PerfumeListItem;
import ru.maisonparfums.perfume.PerfumeRepository;

import java.util.List;
import java.util.Map;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final PerfumeRepository perfumeRepository;
    private final StockService stockService;

    public FavoriteService(FavoriteRepository favoriteRepository, PerfumeRepository perfumeRepository,
                           StockService stockService) {
        this.favoriteRepository = favoriteRepository;
        this.perfumeRepository = perfumeRepository;
        this.stockService = stockService;
    }

    @Transactional(readOnly = true)
    public List<PerfumeListItem> list(Long userId) {
        List<Long> ids = favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(Favorite::getPerfumeId).toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, StockStats> stats = stockService.stockStatsByPerfume();
        return perfumeRepository.findAllById(ids).stream().map(p -> {
            StockStats s = stats.getOrDefault(p.getId(), new StockStats(0, null));
            return new PerfumeListItem(p.getId(), p.getExternalKey(), p.getName(), p.getBrand(),
                    p.getYear(), p.getGender().name(), p.getFamily(), p.getImageUrl(),
                    p.getShopPrice(), p.isShopPriceDemo(),
                    s.availableQuantity(), stockService.isStopListed(s), s.nearestExpiration());
        }).toList();
    }

    @Transactional
    public void add(Long userId, Long perfumeId) {
        if (!perfumeRepository.existsById(perfumeId)) {
            throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
        }
        if (!favoriteRepository.existsByUserIdAndPerfumeId(userId, perfumeId)) {
            favoriteRepository.save(new Favorite(userId, perfumeId));
        }
    }

    @Transactional
    public void remove(Long userId, Long perfumeId) {
        favoriteRepository.deleteByUserIdAndPerfumeId(userId, perfumeId);
    }
}
