package com.dawaa.prescription.exception;

import org.springframework.http.HttpStatus;

/** An error the client should see as {"reason": ..., "message": ...} (contract in contracts/api-contracts.md). */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String reason;

    public ApiException(HttpStatus status, String reason, String message) {
        super(message);
        this.status = status;
        this.reason = reason;
    }

    public HttpStatus getStatus() { return status; }
    public String getReason() { return reason; }
}
