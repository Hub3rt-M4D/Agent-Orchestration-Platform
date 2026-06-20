package com.flabs.workflow_service.shared.exceptions;

import org.springframework.http.HttpStatus;

public abstract class BadRequestException extends BaseException {
    protected BadRequestException(String message, String errorCode) {
        super(message, errorCode, HttpStatus.BAD_REQUEST);
    }
}
