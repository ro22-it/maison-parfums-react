package ru.maisonparfums.perfume;

import java.math.BigDecimal;

public record ShopPriceDto(Long perfumeId, BigDecimal shopPrice, boolean shopPriceDemo) { }
