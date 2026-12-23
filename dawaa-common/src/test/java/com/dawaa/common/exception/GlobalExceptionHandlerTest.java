package com.dawaa.common.exception;

import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void shouldReturnForbiddenResponse() {

        DawaaException exception = new DawaaException(
                "FORBIDDEN",
                "Access denied",
                HttpStatus.FORBIDDEN
        );

        ResponseEntity<Map<String, String>> response =
                handler.handleDawaaException(exception);

        assertEquals(
                HttpStatus.FORBIDDEN,
                response.getStatusCode()
        );

        assertEquals(
                Map.of(
                        "reason", "FORBIDDEN",
                        "message", "Access denied"
                ),
                response.getBody()
        );
    }

    @Test
    void shouldReturnConflictResponse() {

        DawaaException exception = new DawaaException(
                "NO_STOCK",
                "Insufficient stock",
                HttpStatus.CONFLICT
        );

        ResponseEntity<Map<String, String>> response =
                handler.handleDawaaException(exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertEquals(
                Map.of(
                        "reason", "NO_STOCK",
                        "message", "Insufficient stock"
                ),
                response.getBody()
        );
    }

    @Test
    void shouldReturnUnprocessableEntityResponse() {

        DawaaException exception = new DawaaException(
                "LIMIT_REACHED",
                "Dispensing limit exceeded",
                HttpStatus.UNPROCESSABLE_CONTENT
        );

        ResponseEntity<Map<String, String>> response =
                handler.handleDawaaException(exception);

        assertEquals(
                422,
                response.getStatusCode().value()
        );

        assertEquals(
                Map.of(
                        "reason", "LIMIT_REACHED",
                        "message", "Dispensing limit exceeded"
                ),
                response.getBody()
        );
    }
}
