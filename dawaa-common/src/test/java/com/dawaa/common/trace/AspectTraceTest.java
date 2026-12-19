package com.dawaa.common.trace;

import jakarta.servlet.ServletException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;

class AspectTraceTest {

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private AspectTraceFilter filter;

    @BeforeEach
    void setUp() {

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filter = new AspectTraceFilter();

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, response)
        );
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldRecordSingleAspect() {

        AspectTrace.record("RoleAuthorization", "passed");

        assertEquals(
                "RoleAuthorization: passed",
                AspectTrace.current()
        );

        assertEquals(
                "RoleAuthorization: passed",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldPreserveAspectExecutionSequence() {

        AspectTrace.record("RoleAuthorization", "passed");
        AspectTrace.record("Prescription", "passed");
        AspectTrace.record("DispensingLimit", "blocked");

        assertEquals(
                "RoleAuthorization: passed, Prescription: passed, DispensingLimit: blocked",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldReturnEmptyTraceInitially() {

        assertEquals("", AspectTrace.current());

        assertNull(
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldHandleMissingRequestContext() {

        RequestContextHolder.resetRequestAttributes();

        assertDoesNotThrow(
                () -> AspectTrace.record("TestAspect", "passed")
        );

        assertEquals("", AspectTrace.current());
    }

    @Test
    void shouldPreserveHeaderAndCleanTraceAfterRequest()
            throws Exception {

        filter.doFilter(request, response, (req, res) -> {

            AspectTrace.record("RoleAuthorization", "passed");

            assertEquals(
                    "RoleAuthorization: passed",
                    AspectTrace.current()
            );
        });

        assertEquals(
                "RoleAuthorization: passed",
                response.getHeader(AspectTrace.HEADER_NAME)
        );

        assertEquals("", AspectTrace.current());
    }

    @Test
    void shouldCleanTraceWhenRequestFails() {

        assertThrows(
                ServletException.class,
                () -> filter.doFilter(
                        request,
                        response,
                        (req, res) -> {

                            AspectTrace.record(
                                    "Prescription",
                                    "blocked"
                            );

                            throw new ServletException(
                                    "Request failed"
                            );
                        }
                )
        );

        assertEquals("", AspectTrace.current());

        assertEquals(
                "Prescription: blocked",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }

    @Test
    void shouldIsolateDifferentRequests() throws Exception {

        filter.doFilter(request, response, (req, res) -> {
            AspectTrace.record("RoleAuthorization", "passed");
        });

        MockHttpServletRequest secondRequest =
                new MockHttpServletRequest();

        MockHttpServletResponse secondResponse =
                new MockHttpServletResponse();

        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(
                        secondRequest,
                        secondResponse
                )
        );

        filter.doFilter(
                secondRequest,
                secondResponse,
                (req, res) -> {

                    assertEquals("", AspectTrace.current());

                    AspectTrace.record(
                            "RoleAuthorization",
                            "blocked"
                    );
                }
        );

        assertEquals(
                "RoleAuthorization: passed",
                response.getHeader(AspectTrace.HEADER_NAME)
        );

        assertEquals(
                "RoleAuthorization: blocked",
                secondResponse.getHeader(AspectTrace.HEADER_NAME)
        );

        assertEquals("", AspectTrace.current());
    }

    @Test
    void shouldNotChangeCommittedResponse() throws Exception {

        AspectTrace.record("RoleAuthorization", "passed");

        response.flushBuffer();

        assertTrue(response.isCommitted());

        AspectTrace.record("PerformanceMonitor", "normal");

        assertEquals(
                "RoleAuthorization: passed",
                response.getHeader(AspectTrace.HEADER_NAME)
        );
    }
}
