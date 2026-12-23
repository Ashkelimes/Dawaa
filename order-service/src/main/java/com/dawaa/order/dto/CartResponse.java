package com.dawaa.order.dto;

import com.dawaa.order.model.CartItem;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(List<CartItem> items, BigDecimal total) {
}
