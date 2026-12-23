package com.dawaa.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@Service
public class ChargeService {

    private static final Logger log = LoggerFactory.getLogger(ChargeService.class);

    private final double failureRate;
    private final Random random = new Random();
    private final Map<String, String> successfulCharges = new HashMap<>();

    public ChargeService(@Value("${gateway.failure-rate:0.0}") double failureRate) {
        this.failureRate = failureRate;
    }

    public synchronized ChargeResponse charge(ChargeRequest request) {
        String existingRef = successfulCharges.get(request.orderRef());
        if (existingRef != null) {
            log.info("Order {} was already charged, returning {}", request.orderRef(), existingRef);
            return new ChargeResponse(true, existingRef);
        }

        if (random.nextDouble() < failureRate) {
            log.info("Charge for order {} failed (failure injection)", request.orderRef());
            return new ChargeResponse(false, null);
        }

        String transactionRef = "TX-" + UUID.randomUUID();
        successfulCharges.put(request.orderRef(), transactionRef);
        log.info("Charged {} for order {}: {}", request.amount(), request.orderRef(), transactionRef);
        return new ChargeResponse(true, transactionRef);
    }

    public synchronized int successfulChargeCount() {
        return successfulCharges.size();
    }
}
