package ru.maisonparfums.perfume;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ShopPriceRequest(@NotNull @DecimalMin("0.01") BigDecimal price) { }
