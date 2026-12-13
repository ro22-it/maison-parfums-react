package ru.maisonparfums.perfume;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;
import ru.maisonparfums.common.PageResponse;
import ru.maisonparfums.inventory.StockStats;
import ru.maisonparfums.inventory.StockService;
import ru.maisonparfums.offer.OfferDto;
import ru.maisonparfums.offer.OfferRepository;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.math.BigDecimal;

@Service
public class PerfumeService {

    private static final Set<String> SORTABLE = Set.of("name", "year", "createdAt");

    private final PerfumeRepository perfumeRepository;
    private final NoteRepository noteRepository;
    private final StockService stockService;
    private final OfferRepository offerRepository;

    public PerfumeService(PerfumeRepository perfumeRepository, NoteRepository noteRepository,
                          StockService stockService, OfferRepository offerRepository) {
        this.perfumeRepository = perfumeRepository;
        this.noteRepository = noteRepository;
        this.stockService = stockService;
        this.offerRepository = offerRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PerfumeListItem> list(int page, int size, String query, String brand,
                                              String genderParam, String family, Boolean available,
                                              String sort, String direction) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        String sortField = SORTABLE.contains(sort) ? sort : "name";
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;

        Perfume.Gender gender = null;
        if (genderParam != null && !genderParam.isBlank()) {
            try {
                gender = Perfume.Gender.valueOf(genderParam.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST,
                        "gender должен быть одним из: MALE, FEMALE, UNISEX");
            }
        }

        Page<Perfume> result = perfumeRepository.findAll(
                PerfumeSpecifications.byFilter(query, brand, gender, family, available),
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(dir, sortField, "id")));

        Map<Long, StockStats> stats = stockService.stockStatsByPerfume();
        return PageResponse.of(result, p -> toListItem(p, stats.get(p.getId())));
    }

    @Transactional(readOnly = true)
    public PerfumeDetail detail(Long id) {
        Perfume perfume = perfumeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.PERFUME_NOT_FOUND));
        StockStats stats = stockService.statsFor(id);
        List<String> notes = perfume.getNotes().stream().map(Note::getName).sorted().toList();
        List<OfferDto> offers = offerRepository.findByPerfumeId(id).stream().map(OfferDto::of).toList();
        return new PerfumeDetail(perfume.getId(), perfume.getExternalKey(), perfume.getName(),
                perfume.getBrand(), perfume.getYear(), perfume.getGender().name(), perfume.getFamily(),
                perfume.getImageUrl(), perfume.getDescription(), perfume.getShopPrice(), perfume.isShopPriceDemo(), notes,
                stats.availableQuantity(), stockService.isStopListed(stats), stats.nearestExpiration(), offers);
    }

    @Transactional
    public ShopPriceDto updateShopPrice(Long id, BigDecimal price) {
        Perfume perfume = perfumeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.PERFUME_NOT_FOUND));
        perfume.setShopPrice(price);
        return new ShopPriceDto(id, perfume.getShopPrice(), perfume.isShopPriceDemo());
    }

    @Transactional(readOnly = true)
    public List<String> brands() {
        return perfumeRepository.findAllBrands();
    }

    @Transactional(readOnly = true)
    public List<String> notes() {
        return noteRepository.findAll(Sort.by("name")).stream().map(Note::getName).toList();
    }

    @Transactional(readOnly = true)
    public List<PerfumeListItem> cards(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        var stats = stockService.stockStatsByPerfume(ids);
        var items = new java.util.HashMap<Long, PerfumeListItem>();
        perfumeRepository.findAllById(ids).forEach(p -> items.put(p.getId(), toListItem(p, stats.get(p.getId()))));
        return ids.stream().map(items::get).filter(java.util.Objects::nonNull).toList();
    }

    private PerfumeListItem toListItem(Perfume p, StockStats stats) {
        StockStats safe = stats != null ? stats : new StockStats(0, null);
        return new PerfumeListItem(p.getId(), p.getExternalKey(), p.getName(), p.getBrand(),
                p.getYear(), p.getGender().name(), p.getFamily(), p.getImageUrl(), p.getShopPrice(), p.isShopPriceDemo(),
                safe.availableQuantity(), stockService.isStopListed(safe), safe.nearestExpiration());
    }
}
