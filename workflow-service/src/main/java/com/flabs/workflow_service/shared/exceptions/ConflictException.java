package com.flabs.workflow_service.shared.exceptions;

import org.springframework.http.HttpStatus;

public abstract class ConflictException extends BaseException {
    protected ConflictException(String message, String errorCode) {
        super(message, errorCode, HttpStatus.CONFLICT);
    }
}