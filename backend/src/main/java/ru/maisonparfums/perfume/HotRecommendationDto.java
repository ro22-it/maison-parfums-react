package ru.maisonparfums.perfume;

public record HotRecommendationDto(
        Long perfumeId,
        String perfumeName,
        String brand,
        double priority,
        String reason) {
}
