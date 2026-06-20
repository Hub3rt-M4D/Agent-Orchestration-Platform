package com.flabs.workflow_service.shared.exceptions;

import java.util.Objects;

import org.springframework.http.HttpStatus;

public abstract class BaseException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    protected BaseException(String message,
            String errorCode,
            HttpStatus status) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public String getErrorCode() {
        return this.errorCode;
    }

    public HttpStatus geHttpStatus() {
        return status;
    }
}
