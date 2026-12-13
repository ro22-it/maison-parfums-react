package ru.maisonparfums.perfume;

import java.time.LocalDate;
import java.math.BigDecimal;

public record PerfumeListItem(
        Long id,
        String externalKey,
        String name,
        String brand,
        Integer year,
        String gender,
        String family,
        String imageUrl,
        BigDecimal shopPrice,
        boolean shopPriceDemo,
        long availableQuantity,
        boolean isStopListed,
        LocalDate nearestExpiration) {
}
