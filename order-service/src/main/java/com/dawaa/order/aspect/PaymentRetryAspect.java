package com.dawaa.order.aspect;

import com.dawaa.common.annotation.RetryOnFailure;
import com.dawaa.common.trace.AspectTrace;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(4)
@ConditionalOnProperty(name = "dawaa.payment-retry.enabled", havingValue = "true", matchIfMissing = true)
public class PaymentRetryAspect {

    private static final Logger log = LoggerFactory.getLogger(PaymentRetryAspect.class);

    @Around("@annotation(retryOnFailure)")
    public Object retry(ProceedingJoinPoint joinPoint, RetryOnFailure retryOnFailure) throws Throwable {
        int maxAttempts = retryOnFailure.maxAttempts();
        long delayMs = retryOnFailure.initialDelayMs();
        int attempt = 1;

        while (true) {
            try {
                Object result = joinPoint.proceed();
                AspectTrace.record("PaymentRetry", attempt == 1 ? "passed" : "passed after " + attempt + " attempts");
                return result;
            } catch (RuntimeException e) {
                if (attempt >= maxAttempts) {
                    AspectTrace.record("PaymentRetry", "failed after " + attempt + " attempts");
                    throw e;
                }
                log.warn("Attempt {} of {} failed: {}. Retrying in {} ms",
                        attempt, maxAttempts, e.getMessage(), delayMs);
                Thread.sleep(delayMs);
                delayMs = delayMs * 2;
                attempt++;
            }
        }
    }
}
