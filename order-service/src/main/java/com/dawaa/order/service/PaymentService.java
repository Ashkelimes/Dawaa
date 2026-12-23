package com.dawaa.order.service;

import com.dawaa.common.annotation.RetryOnFailure;
import com.dawaa.order.client.PaymentGatewayClient;
import com.dawaa.order.dto.ChargeRequest;
import com.dawaa.order.dto.ChargeResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private final PaymentGatewayClient paymentGatewayClient;

    public PaymentService(PaymentGatewayClient paymentGatewayClient) {
        this.paymentGatewayClient = paymentGatewayClient;
    }

    @RetryOnFailure(maxAttempts = 3)
    public String charge(String orderRef, BigDecimal amount) {
        ChargeResponse response;
        try {
            response = paymentGatewayClient.charge(new ChargeRequest(orderRef, amount));
        } catch (RuntimeException e) {
            throw new PaymentFailedException("The payment gateway could not be reached, nothing was charged.");
        }

        if (response == null || !response.success()) {
            throw new PaymentFailedException("The payment was declined, nothing was charged.");
        }
        return response.transactionRef();
    }
}
