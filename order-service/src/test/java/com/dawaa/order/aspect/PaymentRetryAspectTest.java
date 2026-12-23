package com.dawaa.order.aspect;

import com.dawaa.order.client.PaymentGatewayClient;
import com.dawaa.order.dto.ChargeResponse;
import com.dawaa.order.service.PaymentFailedException;
import com.dawaa.order.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
class PaymentRetryAspectTest {

    @Autowired
    private PaymentService paymentService;

    @MockitoBean
    private PaymentGatewayClient paymentGatewayClient;

    private final ChargeResponse success = new ChargeResponse(true, "TX-1");
    private final ChargeResponse failure = new ChargeResponse(false, null);

    @Test
    void paymentServiceIsProxied() {
        assertThat(AopUtils.isAopProxy(paymentService)).isTrue();
    }

    @Test
    void successOnFirstAttemptCallsGatewayOnce() {
        when(paymentGatewayClient.charge(any())).thenReturn(success);

        assertThat(paymentService.charge("ORD-1", BigDecimal.TEN)).isEqualTo("TX-1");

        verify(paymentGatewayClient, times(1)).charge(any());
    }

    @Test
    void recoversOnThirdAttemptAfter200And400msDelays() {
        when(paymentGatewayClient.charge(any())).thenReturn(failure, failure, success);

        long start = System.currentTimeMillis();
        String transactionRef = paymentService.charge("ORD-1", BigDecimal.TEN);
        long elapsed = System.currentTimeMillis() - start;

        assertThat(transactionRef).isEqualTo("TX-1");
        verify(paymentGatewayClient, times(3)).charge(any());
        assertThat(elapsed).isBetween(600L, 1500L);
    }

    @Test
    void secondAttemptWaits200ms() {
        when(paymentGatewayClient.charge(any())).thenReturn(failure, success);

        long start = System.currentTimeMillis();
        paymentService.charge("ORD-1", BigDecimal.TEN);
        long elapsed = System.currentTimeMillis() - start;

        verify(paymentGatewayClient, times(2)).charge(any());
        assertThat(elapsed).isBetween(200L, 590L);
    }

    @Test
    void stopsAfterThreeAttemptsAndThrowsLastFailure() {
        when(paymentGatewayClient.charge(any())).thenReturn(failure);

        assertThatThrownBy(() -> paymentService.charge("ORD-1", BigDecimal.TEN))
                .isInstanceOf(PaymentFailedException.class);

        verify(paymentGatewayClient, times(3)).charge(any());
    }

    @Test
    void unreachableGatewayIsAlsoRetried() {
        when(paymentGatewayClient.charge(any()))
                .thenThrow(new RuntimeException("connection refused"))
                .thenReturn(success);

        assertThat(paymentService.charge("ORD-1", BigDecimal.TEN)).isEqualTo("TX-1");

        verify(paymentGatewayClient, times(2)).charge(any());
    }
}
