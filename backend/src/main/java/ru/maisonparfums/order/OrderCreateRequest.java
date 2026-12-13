package ru.maisonparfums.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderCreateRequest(
        @NotEmpty(message = "Список товаров не может быть пустым") List<@Valid Item> items) {

    public record Item(
            @NotNull(message = "perfumeId обязателен") Long perfumeId,
            @NotNull(message = "Количество обязательно") @Min(value = 1, message = "Количество должно быть положительным") Integer quantity) {
    }
}
