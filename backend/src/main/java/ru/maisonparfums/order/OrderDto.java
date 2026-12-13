package ru.maisonparfums.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(Long id, String status, BigDecimal totalAmount, Instant createdAt,
                       List<ItemDto> items) {

    public record ItemDto(Long perfumeId, String perfumeName, String brand,
                          int quantity, BigDecimal unitPrice) {
    }
}
