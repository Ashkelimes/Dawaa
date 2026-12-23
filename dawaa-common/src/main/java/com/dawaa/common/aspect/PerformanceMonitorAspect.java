package com.dawaa.common.aspect;

import com.dawaa.common.trace.AspectTrace;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;

import java.util.concurrent.TimeUnit;

@Aspect
@Order(0)
public class PerformanceMonitorAspect {

    private static final Logger logger =
            LoggerFactory.getLogger(PerformanceMonitorAspect.class);

    private final long thresholdMs;

    public PerformanceMonitorAspect() {
        this(500);
    }

    public PerformanceMonitorAspect(long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    @Around("execution(* com.dawaa..service..*(..))")
    public Object monitor(
            ProceedingJoinPoint joinPoint
    ) throws Throwable {

        long startTime = System.nanoTime();

        try {

            return joinPoint.proceed();

        } finally {

            long durationNanos =
                    System.nanoTime() - startTime;

            long durationMs =
                    TimeUnit.NANOSECONDS.toMillis(durationNanos);

            boolean slow = durationNanos >
                    TimeUnit.MILLISECONDS.toNanos(thresholdMs);

            if (slow) {

                logger.warn(
                        "Slow service method: {} took {} ms",
                        joinPoint.getSignature().toShortString(),
                        durationMs
                );
            }

            AspectTrace.record(
                    "PerformanceMonitor",
                    slow ? "slow" : "normal"
            );
        }
    }
}
