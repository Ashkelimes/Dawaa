package com.dawaa.common.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DawaaException.class)
    public ResponseEntity<Map<String, String>> handleDawaaException(
            DawaaException exception
    ) {

        return ResponseEntity
                .status(exception.getStatus())
                .body(Map.of(
                        "reason", exception.getReason(),
                        "message", exception.getMessage()
                ));
    }
}
