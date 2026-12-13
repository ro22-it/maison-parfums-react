package ru.maisonparfums.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
        @NotNull(message = "Оценка обязательна")
        @Min(value = 1, message = "Оценка должна быть от 1 до 5")
        @Max(value = 5, message = "Оценка должна быть от 1 до 5") Integer rating,
        @NotBlank(message = "Текст отзыва обязателен")
        @Size(min = 5, max = 1000, message = "Текст отзыва должен быть от 5 до 1000 символов") String reviewText) {
}
