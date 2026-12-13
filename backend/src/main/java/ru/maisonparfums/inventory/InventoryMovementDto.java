package ru.maisonparfums.inventory;

import java.time.Instant;

public record InventoryMovementDto(
        String type,
        String reference,
        Long perfumeId,
        String perfumeName,
        String brand,
        int quantityChange,
        Instant happenedAt) {
}
