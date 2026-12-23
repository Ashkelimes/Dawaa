package com.dawaa.common.aspect;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.common.exception.DawaaException;
import com.dawaa.common.trace.AspectTrace;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;

class RoleAuthorizationAspectTest {

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private ProtectedService target;
    private ProtectedService proxy;

    @BeforeEach
    void setUp() {

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, response)
        );

        target = new ProtectedService();

        AspectJProxyFactory factory =
                new AspectJProxyFactory(target);

        factory.setProxyTargetClass(true);
        factory.addAspect(new RoleAuthorizationAspect());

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
    void shouldAllowAdmin() {

        authenticate("ADMIN");

        assertEquals("success", proxy.adminOperation());
        assertEquals(1, target.executions);

        assertEquals(
                "RoleAuthorization: passed",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldRejectCustomerForAdminOperation() {

        authenticate("CUSTOMER");

        DawaaException exception = assertThrows(
                DawaaException.class,
                () -> proxy.adminOperation()
        );

        assertEquals("FORBIDDEN", exception.getReason());
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        assertEquals(0, target.executions);

        assertEquals(
                "RoleAuthorization: blocked",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldAllowPharmacistForMultipleRoles() {

        authenticate("PHARMACIST");

        assertEquals("success", proxy.staffOperation());
        assertEquals(1, target.executions);
    }

    @Test
    void shouldAllowAdminForMultipleRoles() {

        authenticate("ADMIN");

        assertEquals("success", proxy.staffOperation());
        assertEquals(1, target.executions);
    }

    @Test
    void shouldRejectMissingIdentity() {

        assertThrows(
                DawaaException.class,
                () -> proxy.adminOperation()
        );

        assertEquals(0, target.executions);
    }

    @Test
    void shouldRejectInvalidRole() {

        authenticate("INVALID_ROLE");

        assertThrows(
                DawaaException.class,
                () -> proxy.adminOperation()
        );

        assertEquals(0, target.executions);
    }

    @Test
    void shouldRejectMissingRequestContext() {

        RequestContextHolder.resetRequestAttributes();

        assertThrows(
                DawaaException.class,
                () -> proxy.adminOperation()
        );

        assertEquals(0, target.executions);
    }

    @Test
    void shouldAllowUnprotectedMethod() {

        assertEquals("public", proxy.publicOperation());

        assertNull(
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldRejectMissingUserId() {

        request.addHeader("X-User-Role", "ADMIN");

        assertThrows(
                DawaaException.class,
                () -> proxy.adminOperation()
        );

        assertEquals(0, target.executions);
    }

    public static class ProtectedService {

        int executions = 0;

        @RequiresRole(Role.ADMIN)
        public String adminOperation() {
            executions++;
            return "success";
        }

        @RequiresRole({Role.ADMIN, Role.PHARMACIST})
        public String staffOperation() {
            executions++;
            return "success";
        }

        public String publicOperation() {
            return "public";
        }
    }
}
