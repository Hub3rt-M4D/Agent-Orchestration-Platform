package com.flabs.workflow_service.shared.exceptions;

import java.time.Instant;

public record ErrorResponse(
        String errorCode,
        String message,
        int status,
        Instant timestamp) {

    public static ErrorResponse from(BaseException ex) {
        return new ErrorResponse(
                ex.getErrorCode(),
                ex.getMessage(),
                ex.geHttpStatus().value(),
                Instant.now());
    }
}
