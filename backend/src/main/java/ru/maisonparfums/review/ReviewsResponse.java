package ru.maisonparfums.review;

import java.util.List;

public record ReviewsResponse(List<ReviewDto> reviews, long count, Double averageRating) {
}
