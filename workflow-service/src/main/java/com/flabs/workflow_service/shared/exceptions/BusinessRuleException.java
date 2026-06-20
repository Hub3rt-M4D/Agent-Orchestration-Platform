package com.flabs.workflow_service.shared.exceptions;

import org.springframework.http.HttpStatus;

public abstract class BusinessRuleException extends BaseException {
    protected BusinessRuleException(String message, String errorCode) {
        super(message, errorCode, HttpStatus.UNPROCESSABLE_CONTENT);
    }
}
