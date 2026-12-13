package ru.maisonparfums.inventory;

import java.time.LocalDate;

public record ExpiringBatchDto(
        Long batchId,
        Long perfumeId,
        String perfumeName,
        String brand,
        String deliveryNumber,
        int quantityAvailable,
        LocalDate expiresAt,
        long daysUntilExpiration) {

    public static ExpiringBatchDto of(Batch batch, String perfumeName, String brand) {
        return new ExpiringBatchDto(batch.getId(), batch.getPerfumeId(), perfumeName, brand,
                batch.getDeliveryItem().getDelivery().getDeliveryNumber(),
                batch.getQuantityAvailable(), batch.getExpiresAt(),
                java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiresAt()));
    }
}
