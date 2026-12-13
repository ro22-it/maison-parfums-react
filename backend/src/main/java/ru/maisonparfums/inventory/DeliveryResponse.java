package ru.maisonparfums.inventory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DeliveryResponse(Long id, String deliveryNumber, LocalDate deliveredAt,
                               String supplierName, List<ItemDto> items) {

    public record ItemDto(Long perfumeId, int quantity, BigDecimal unitCost,
                          Long batchId, LocalDate expiresAt) {
    }
}
