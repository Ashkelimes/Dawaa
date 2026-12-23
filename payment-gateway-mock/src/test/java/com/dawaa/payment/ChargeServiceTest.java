package com.dawaa.payment;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ChargeServiceTest {

    @Test
    void successfulChargeReturnsTransactionRef() {
        ChargeService service = new ChargeService(0.0);

        ChargeResponse response = service.charge(new ChargeRequest("ORD-1", new BigDecimal("50")));

        assertThat(response.success()).isTrue();
        assertThat(response.transactionRef()).startsWith("TX-");
    }

    @Test
    void sameOrderIsNotChargedTwice() {
        ChargeService service = new ChargeService(0.0);

        ChargeResponse first = service.charge(new ChargeRequest("ORD-1", new BigDecimal("50")));
        ChargeResponse second = service.charge(new ChargeRequest("ORD-1", new BigDecimal("50")));

        assertThat(second.success()).isTrue();
        assertThat(second.transactionRef()).isEqualTo(first.transactionRef());
        assertThat(service.successfulChargeCount()).isEqualTo(1);
    }

    @Test
    void failureRateOneAlwaysFails() {
        ChargeService service = new ChargeService(1.0);

        ChargeResponse response = service.charge(new ChargeRequest("ORD-1", new BigDecimal("50")));

        assertThat(response.success()).isFalse();
        assertThat(response.transactionRef()).isNull();
        assertThat(service.successfulChargeCount()).isZero();
    }
}
