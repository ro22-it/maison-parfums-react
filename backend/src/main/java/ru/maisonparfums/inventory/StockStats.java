package ru.maisonparfums.inventory;

import java.time.LocalDate;

public record StockStats(long availableQuantity, LocalDate nearestExpiration) {
}
