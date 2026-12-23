package com.dawaa.common.exception;

import org.springframework.http.HttpStatus;

public class DawaaException extends RuntimeException {

    private final String reason;
    private final HttpStatus status;

    public DawaaException(
            String reason,
            String message,
            HttpStatus status
    ) {
        super(message);
        this.reason = reason;
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
