package com.dawaa.order.dto;

import java.math.BigDecimal;

public record DrugDto(
        Long id,
        String name,
        String category,
        BigDecimal price,
        Classification classification,
        Integer maxQtyPer30Days,
        Integer stock
) {
}
