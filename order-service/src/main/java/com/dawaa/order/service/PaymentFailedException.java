package com.dawaa.order.service;

import com.dawaa.common.exception.DawaaException;
import org.springframework.http.HttpStatus;

public class PaymentFailedException extends DawaaException {

    public PaymentFailedException(String message) {
        super("PAYMENT_FAILED", message, HttpStatus.PAYMENT_REQUIRED);
    }
}
