package com.dawaa.common.config;

import com.dawaa.common.annotation.*;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.common.audit.AuditTargetResolver;
import com.dawaa.common.exception.DawaaException;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.AfterThrowing;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = AuditTransactionIntegrationTest.TestApplication.class,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:dawaa_audit_tx;DB_CLOSE_DELAY=-1",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "dawaa.audit.persistence-enabled=true"
        }
)
class AuditTransactionIntegrationTest {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    BusinessService service;

    @Autowired
    AuditControl control;

    @BeforeEach
    void setUp() {

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS test_business (
                    id INT PRIMARY KEY
                )
                """);

        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS test_audit (
                    target_id VARCHAR(100)
                )
                """);

        jdbc.update("DELETE FROM test_audit");
        jdbc.update("DELETE FROM test_business");

        control.reset();

        authenticate("PHARMACIST");
    }

    @AfterEach
    void cleanUp() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void authenticate(String role) {

        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.addHeader("X-User-Id", "1");
        request.addHeader("X-User-Role", role);

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(
                        request,
                        new MockHttpServletResponse()
                )
        );
    }

    private int businessCount() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM test_business",
                Integer.class
        );
    }

    private int auditCount() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM test_audit",
                Integer.class
        );
    }

    @Test
    void successfulOperationCommitsBusinessAndAudit() {

        assertEquals("prescription:1", service.approve(false));

        assertEquals(1, businessCount());
        assertEquals(1, auditCount());
        assertTrue(control.auditInsideTransaction);
        assertFalse(control.compensationCalled);
    }

    @Test
    void failedBusinessOperationRollsBack() {

        assertThrows(
                IllegalStateException.class,
                () -> service.approve(true)
        );

        assertEquals(0, businessCount());
        assertEquals(0, auditCount());

        assertTrue(control.compensationCalled);
        assertTrue(control.compensationOutsideTransaction);
    }

    @Test
    void failedAuditRollsBackBusinessAndAudit() {

        control.failAudit = true;

        assertThrows(
                IllegalStateException.class,
                () -> service.approve(false)
        );

        assertEquals(0, businessCount());
        assertEquals(0, auditCount());

        assertTrue(control.auditInsideTransaction);
        assertTrue(control.compensationCalled);
        assertTrue(control.compensationOutsideTransaction);
        assertEquals(0, control.businessCountAtCompensation);
    }

    @Test
    void unauthorizedOperationDoesNotWriteAnything() {

        authenticate("CUSTOMER");

        assertThrows(
                DawaaException.class,
                () -> service.approve(false)
        );

        assertEquals(0, businessCount());
        assertEquals(0, auditCount());
        assertFalse(control.compensationCalled);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestApplication {

        @Bean
        AuditControl auditControl() {
            return new AuditControl();
        }

        @Bean
        BusinessService businessService(JdbcTemplate jdbc) {
            return new BusinessService(jdbc);
        }

        @Bean
        AuditTargetResolver auditTargetResolver() {
            return (action, arguments, result) -> (String) result;
        }

        @Bean
        AuditWriter auditWriter(
                JdbcTemplate jdbc,
                AuditControl control
        ) {

            return record -> {

                control.auditInsideTransaction =
                        TransactionSynchronizationManager
                                .isActualTransactionActive();

                jdbc.update(
                        "INSERT INTO test_audit VALUES (?)",
                        record.getTarget()
                );

                if (control.failAudit) {
                    throw new IllegalStateException("Audit failed");
                }
            };
        }

        @Bean
        TestCompensationAspect compensationAspect(
                JdbcTemplate jdbc,
                AuditControl control
        ) {
            return new TestCompensationAspect(jdbc, control);
        }
    }

    static class AuditControl {

        boolean failAudit;
        boolean auditInsideTransaction;
        boolean compensationCalled;
        boolean compensationOutsideTransaction;
        int businessCountAtCompensation;

        void reset() {
            failAudit = false;
            auditInsideTransaction = false;
            compensationCalled = false;
            compensationOutsideTransaction = false;
            businessCountAtCompensation = -1;
        }
    }

    public static class BusinessService {

        private final JdbcTemplate jdbc;

        public BusinessService(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        @Transactional
        @RequiresRole(Role.PHARMACIST)
        @ComplianceAudit(action = "APPROVE")
        @ReleaseStockOnFailure
        public String approve(boolean fail) {

            jdbc.update("INSERT INTO test_business VALUES (1)");

            if (fail) {
                throw new IllegalStateException("Business failed");
            }

            return "prescription:1";
        }
    }

    @Aspect
    @Order(6)
    public static class TestCompensationAspect {

        private final JdbcTemplate jdbc;
        private final AuditControl control;

        public TestCompensationAspect(
                JdbcTemplate jdbc,
                AuditControl control
        ) {
            this.jdbc = jdbc;
            this.control = control;
        }

        @AfterThrowing(
                "@annotation(com.dawaa.common.annotation.ReleaseStockOnFailure)"
        )
        public void compensate() {

            control.compensationCalled = true;

            control.compensationOutsideTransaction =
                    !TransactionSynchronizationManager
                            .isActualTransactionActive();

            control.businessCountAtCompensation =
                    jdbc.queryForObject(
                            "SELECT COUNT(*) FROM test_business",
                            Integer.class
                    );
        }
    }
}
