package ru.maisonparfums.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DeliveryRequest(
        @NotNull(message = "supplierId обязателен") Long supplierId,
        @NotBlank(message = "Номер поставки обязателен") String deliveryNumber,
        @NotNull(message = "Дата поставки обязательна") LocalDate deliveredAt,
        @NotEmpty(message = "Список позиций не может быть пустым") List<@Valid Item> items) {

    public record Item(
            @NotNull(message = "perfumeId обязателен") Long perfumeId,
            @NotNull(message = "Количество обязательно") @Min(value = 1, message = "Количество должно быть положительным") Integer quantity,
            @NotNull(message = "Себестоимость обязательна") @DecimalMin(value = "0.0", inclusive = false, message = "Себестоимость должна быть положительной") BigDecimal unitCost,
            @NotNull(message = "Срок годности обязателен") @Min(value = 1, message = "Срок годности должен быть положительным") Integer shelfLifeDays) {
    }
}
