package com.dawaa.common.aspect;

import com.dawaa.common.annotation.ComplianceAudit;
import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.audit.AuditRecord;
import com.dawaa.common.audit.AuditWriter;
import com.dawaa.common.audit.AuditTargetResolver;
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

import java.util.ArrayList;
import java.util.List;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ComplianceAuditAspectTest {

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private List<AuditRecord> records;
    private AuditedService proxy;

    @BeforeEach
    void setUp() {

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, response)
        );

        records = new ArrayList<>();

        AuditWriter writer = records::add;

        AuditTargetResolver resolver =
                (action, arguments, result) ->
                        result.toString();

        AspectJProxyFactory factory =
                new AspectJProxyFactory(new AuditedService());

        factory.setProxyTargetClass(true);

        factory.addAspect(new RoleAuthorizationAspect());

        factory.addAspect(
                new ComplianceAuditAspect(writer, resolver)
        );

        proxy = factory.getProxy();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private void authenticate(String role) {

        request.addHeader("X-User-Id", "15");
        request.addHeader("X-User-Role", role);
    }

    @Test
    void shouldAuditSuccessfulApproval() {

        authenticate("PHARMACIST");

        Instant before = Instant.now();

        assertEquals("Prescription:104", proxy.approve());

        assertEquals(1, records.size());

        AuditRecord record = records.get(0);

        assertEquals("15", record.getActor());
        assertEquals(Role.PHARMACIST, record.getRole());

        assertEquals(
                "PRESCRIPTION_APPROVED",
                record.getAction()
        );

        assertEquals(
                "Prescription:104",
                record.getTarget()
        );

        assertNotNull(record.getTimestamp());

        assertFalse(
                record.getTimestamp().isBefore(before)
        );

        assertFalse(
                record.getTimestamp().isAfter(Instant.now())
        );
    }

    @Test
    void shouldAuditSuccessfulRejection() {

        authenticate("PHARMACIST");

        proxy.reject();

        assertEquals(1, records.size());

        assertEquals(
                "PRESCRIPTION_REJECTED",
                records.get(0).getAction()
        );
    }

    @Test
    void shouldAuditSuccessfulCheckout() {

        authenticate("CUSTOMER");

        proxy.checkout();

        assertEquals(1, records.size());

        AuditRecord record = records.get(0);

        assertEquals("ORDER_PLACED", record.getAction());
        assertEquals("Order:501", record.getTarget());
        assertEquals(Role.CUSTOMER, record.getRole());
    }

    @Test
    void shouldNotAuditFailedOperation() {

        authenticate("PHARMACIST");

        assertThrows(
                IllegalStateException.class,
                () -> proxy.failedOperation()
        );

        assertTrue(records.isEmpty());
    }

    @Test
    void shouldNotAuditUnauthorizedOperation() {

        authenticate("CUSTOMER");

        assertThrows(
                DawaaException.class,
                () -> proxy.approve()
        );

        assertTrue(records.isEmpty());
    }

    @Test
    void shouldNotAuditMissingIdentity() {

        assertThrows(
                DawaaException.class,
                () -> proxy.approve()
        );

        assertTrue(records.isEmpty());
    }

    @Test
    void shouldRecordAuditInAspectTrace() {

        authenticate("PHARMACIST");

        proxy.approve();

        assertEquals(
                "RoleAuthorization: passed, ComplianceAudit: recorded",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldAppendMultipleAuditRecords() {

        authenticate("PHARMACIST");

        proxy.approve();
        proxy.reject();

        assertEquals(2, records.size());

        assertEquals(
                "PRESCRIPTION_APPROVED",
                records.get(0).getAction()
        );

        assertEquals(
                "PRESCRIPTION_REJECTED",
                records.get(1).getAction()
        );
    }

    @Test
    void shouldIgnoreUnannotatedMethod() {

        proxy.publicOperation();

        assertTrue(records.isEmpty());
    }

    public static class AuditedService {

        @RequiresRole(Role.PHARMACIST)
        @ComplianceAudit(action = "PRESCRIPTION_APPROVED")
        public String approve() {
            return "Prescription:104";
        }

        @RequiresRole(Role.PHARMACIST)
        @ComplianceAudit(action = "PRESCRIPTION_REJECTED")
        public String reject() {
            return "Prescription:105";
        }

        @RequiresRole(Role.CUSTOMER)
        @ComplianceAudit(action = "ORDER_PLACED")
        public String checkout() {
            return "Order:501";
        }

        @RequiresRole(Role.PHARMACIST)
        @ComplianceAudit(action = "PRESCRIPTION_APPROVED")
        public String failedOperation() {
            throw new IllegalStateException("Operation failed");
        }

        public String publicOperation() {
            return "public";
        }
    }
}
