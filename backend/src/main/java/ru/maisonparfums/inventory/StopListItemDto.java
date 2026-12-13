package ru.maisonparfums.inventory;

public record StopListItemDto(
        Long perfumeId,
        String perfumeName,
        String brand,
        long totalAvailable) {
}
