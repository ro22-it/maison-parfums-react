package ru.maisonparfums.order;

import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(@NotNull(message = "Статус обязателен") String status) {
}
