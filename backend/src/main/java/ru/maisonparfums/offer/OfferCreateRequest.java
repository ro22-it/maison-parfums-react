package ru.maisonparfums.offer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record OfferCreateRequest(
        @NotNull(message = "perfumeId обязателен") Long perfumeId,
        @NotNull(message = "storeId обязателен") Long storeId,
        @NotNull(message = "Объём обязателен") @Min(value = 1, message = "Объём должен быть положительным") Integer volumeMl,
        @NotNull(message = "Цена обязательна") @DecimalMin(value = "0.01", message = "Цена должна быть положительной") BigDecimal price,
        @NotBlank(message = "Валюта обязательна") @Pattern(regexp = "^[A-Z]{3}$", message = "Валюта должна быть кодом из 3 букв") String currency,
        @NotBlank(message = "Ссылка на товар обязательна") @Pattern(regexp = "^https://.+", message = "Нужна ссылка HTTPS на товар")
        @Size(max = 500) String productUrl,
        @Size(max = 200) String priceCondition) {
}
