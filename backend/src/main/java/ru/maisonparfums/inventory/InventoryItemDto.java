package ru.maisonparfums.inventory;

import java.time.LocalDate;

public record InventoryItemDto(
        Long perfumeId,
        String perfumeName,
        String brand,
        long totalAvailable,
        boolean isStopListed,
        LocalDate nearestExpiration,
        int batchCount) {
}
