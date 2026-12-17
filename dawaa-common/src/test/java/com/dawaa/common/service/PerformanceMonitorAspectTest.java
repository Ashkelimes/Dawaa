package com.dawaa.common.service;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.aspect.PerformanceMonitorAspect;
import com.dawaa.common.aspect.RoleAuthorizationAspect;
import com.dawaa.common.exception.DawaaException;
import com.dawaa.common.trace.AspectTrace;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;

class PerformanceMonitorAspectTest {

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private SampleService proxy;

    @BeforeEach
    void setUp() {

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, response)
        );

        AspectJProxyFactory factory =
                new AspectJProxyFactory(new SampleService());

        factory.setProxyTargetClass(true);

        factory.addAspect(new PerformanceMonitorAspect(500));
        factory.addAspect(new RoleAuthorizationAspect());

        proxy = factory.getProxy();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldRecordNormalOperation() {

        assertEquals("fast", proxy.fastOperation());

        assertEquals(
                "PerformanceMonitor: normal",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldDetectSlowOperation() {

        assertEquals("slow", proxy.slowOperation());

        assertEquals(
                "PerformanceMonitor: slow",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldPreserveReturnValue() {

        assertEquals(42, proxy.calculate());
    }

    @Test
    void shouldPreserveBusinessException() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> proxy.failedOperation()
        );

        assertEquals(
                "Business operation failed",
                exception.getMessage()
        );
    }

    @Test
    void shouldMonitorFailedOperation() {

        assertThrows(
                IllegalStateException.class,
                () -> proxy.failedOperation()
        );

        assertNotNull(
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldWrapSuccessfulAuthorization() {

        request.addHeader("X-User-Id", "15");
        request.addHeader("X-User-Role", "ADMIN");

        assertEquals("authorized", proxy.protectedOperation());

        assertEquals(
                "RoleAuthorization: passed, PerformanceMonitor: normal",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldMonitorBlockedAuthorization() {

        request.addHeader("X-User-Id", "15");
        request.addHeader("X-User-Role", "CUSTOMER");

        assertThrows(
                DawaaException.class,
                () -> proxy.protectedOperation()
        );

        assertEquals(
                "RoleAuthorization: blocked, PerformanceMonitor: normal",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldSupportCustomThreshold() {

        AspectJProxyFactory factory =
                new AspectJProxyFactory(new SampleService());

        factory.setProxyTargetClass(true);

        factory.addAspect(new PerformanceMonitorAspect(100));

        SampleService customProxy = factory.getProxy();

        customProxy.mediumOperation();

        assertEquals(
                "PerformanceMonitor: slow",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    public static class SampleService {

        public String fastOperation() {
            return "fast";
        }

        public String slowOperation() {
            delay(700);
            return "slow";
        }

        public String mediumOperation() {
            delay(200);
            return "medium";
        }

        public int calculate() {
            return 42;
        }

        public String failedOperation() {
            throw new IllegalStateException(
                    "Business operation failed"
            );
        }

        @RequiresRole(Role.ADMIN)
        public String protectedOperation() {
            return "authorized";
        }

        private void delay(long milliseconds) {

            try {

                Thread.sleep(milliseconds);

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                throw new IllegalStateException(exception);
            }
        }
    }
}
