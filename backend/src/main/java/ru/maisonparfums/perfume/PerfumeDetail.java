package ru.maisonparfums.perfume;

import ru.maisonparfums.offer.OfferDto;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

public record PerfumeDetail(
        Long id,
        String externalKey,
        String name,
        String brand,
        Integer year,
        String gender,
        String family,
        String imageUrl,
        String description,
        BigDecimal shopPrice,
        boolean shopPriceDemo,
        List<String> notes,
        long availableQuantity,
        boolean isStopListed,
        LocalDate nearestExpiration,
        List<OfferDto> offers) {
}
