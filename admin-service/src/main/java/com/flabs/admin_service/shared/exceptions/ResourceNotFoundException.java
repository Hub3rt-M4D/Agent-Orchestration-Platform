package com.flabs.admin_service.shared.exceptions;

import org.springframework.http.HttpStatus;

public abstract class ResourceNotFoundException extends BaseException {

    protected ResourceNotFoundException(String resource, Object identifier, String errorCode) {
        super(
                String.format("%s with identifier '%s' was not found", resource, identifier),
                errorCode,
                HttpStatus.NOT_FOUND);
    }
}
