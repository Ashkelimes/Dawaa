package com.dawaa.order.dto;

import java.math.BigDecimal;

public record ChargeRequest(String orderRef, BigDecimal amount) {
}
