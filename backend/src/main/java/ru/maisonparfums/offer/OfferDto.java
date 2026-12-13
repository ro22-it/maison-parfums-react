package ru.maisonparfums.offer;

import java.math.BigDecimal;
import java.time.Instant;

public record OfferDto(
        Long id,
        String storeName,
        Integer volumeMl,
        String packaging,
        BigDecimal price,
        String currency,
        String productUrl,
        String priceCondition,
        Instant checkedAt,
        OfferSource source,
        OfferStatus status,
        boolean demo) {

    public static OfferDto of(Offer offer) {
        String productUrl = offer.getProductUrl();
        boolean demo = offer.getSource() == OfferSource.DEMO;
        return new OfferDto(offer.getId(), offer.getStore().getName(), offer.getVolumeMl(), offer.getPackaging(),
                offer.getPrice(), offer.getCurrency(), productUrl, offer.getPriceCondition(), offer.getCheckedAt(),
                offer.getSource(), offer.getStatus(), demo);
    }
}
