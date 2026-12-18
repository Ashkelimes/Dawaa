package com.dawaa.payment;

import java.math.BigDecimal;

public record ChargeRequest(String orderRef, BigDecimal amount) {
}
