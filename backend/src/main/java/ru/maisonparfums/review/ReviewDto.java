package ru.maisonparfums.review;

import java.time.Instant;

public record ReviewDto(Long id, int rating, String reviewText, String authorName, Instant createdAt) {
}
