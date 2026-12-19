package com.dawaa.user.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class AuthValidationHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            MethodArgumentNotValidException exception
    ) {
        var error = exception.getBindingResult().getFieldError();

        String message = error == null
                ? "Invalid request."
                : error.getField() + ": " + error.getDefaultMessage();

        return ResponseEntity.badRequest().body(Map.of(
                "reason", "VALIDATION_ERROR",
                "message", message
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleMalformedRequest(
            HttpMessageNotReadableException exception
    ) {
        return ResponseEntity.badRequest().body(Map.of(
                "reason", "INVALID_REQUEST",
                "message", "Request body is missing or malformed."
        ));
    }
}
