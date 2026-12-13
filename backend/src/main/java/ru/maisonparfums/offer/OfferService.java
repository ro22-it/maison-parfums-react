package ru.maisonparfums.offer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maisonparfums.common.BusinessException;
import ru.maisonparfums.common.ErrorCode;
import ru.maisonparfums.perfume.PerfumeRepository;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;

@Service
public class OfferService {

    private final OfferRepository offerRepository;
    private final StoreRepository storeRepository;
    private final PerfumeRepository perfumeRepository;

    public OfferService(OfferRepository offerRepository, StoreRepository storeRepository,
                        PerfumeRepository perfumeRepository) {
        this.offerRepository = offerRepository;
        this.storeRepository = storeRepository;
        this.perfumeRepository = perfumeRepository;
    }

    @Transactional(readOnly = true)
    public List<OfferDto> offersForPerfume(Long perfumeId) {
        if (!perfumeRepository.existsById(perfumeId)) {
            throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
        }
        return offerRepository.findByPerfumeId(perfumeId).stream().map(OfferDto::of).toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<OfferDto>> offersForCatalog(List<Long> ids) {
        if (ids.isEmpty() || ids.size() > 100 || ids.stream().anyMatch(id -> id == null || id < 1)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Укажите от 1 до 100 идентификаторов ароматов");
        }
        Map<Long, List<OfferDto>> result = new HashMap<>();
        ids.forEach(id -> result.put(id, new ArrayList<>()));
        for (Offer offer : offerRepository.findByPerfumeIds(ids)) {
            result.get(offer.getPerfumeId()).add(OfferDto.of(offer));
        }
        return result;
    }

    @Transactional
    public OfferDto create(OfferCreateRequest request) {
        if (!perfumeRepository.existsById(request.perfumeId())) {
            throw new BusinessException(ErrorCode.PERFUME_NOT_FOUND);
        }
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Магазин не найден"));
        URI productUri;
        try {
            productUri = URI.create(request.productUrl());
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Неверная ссылка на товар");
        }
        String path = productUri.getPath();
        if (!"https".equalsIgnoreCase(productUri.getScheme()) || path == null || path.isBlank() || path.equals("/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Нужна ссылка на конкретную карточку товара");
        }
        String storeHost = URI.create(store.getWebsiteUrl()).getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        String productHost = productUri.getHost() == null ? null : productUri.getHost().toLowerCase(Locale.ROOT);
        if (productHost == null || !(productHost.equals(storeHost) || productHost.endsWith("." + storeHost))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Ссылка должна вести на сайт выбранного магазина");
        }
        Offer offer = offerRepository.findCurrent(request.perfumeId(), request.storeId(), request.volumeMl())
                .orElseGet(() -> new Offer(request.perfumeId(), store, request.volumeMl(),
                        request.price(), request.currency(), request.productUrl()));
        String priceCondition = request.priceCondition() == null ? null : request.priceCondition().trim();
        offer.update(request.price(), request.currency(), request.productUrl(), OfferSource.MANUAL,
                priceCondition == null || priceCondition.isBlank() ? null : priceCondition);
        return OfferDto.of(offerRepository.save(offer));
    }
}
