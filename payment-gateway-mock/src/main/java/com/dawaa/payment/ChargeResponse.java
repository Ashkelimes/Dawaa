package com.dawaa.payment;

public record ChargeResponse(boolean success, String transactionRef) {
}
