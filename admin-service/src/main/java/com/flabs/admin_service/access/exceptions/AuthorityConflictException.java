package com.flabs.admin_service.access.exceptions;

import com.flabs.admin_service.shared.exceptions.ConflictException;

public class AuthorityConflictException extends ConflictException {

    public AuthorityConflictException(String code) {
        super(String.format("Authority with code '%s' already exists", code), "AUTHORITY_ALREADY_EXISTS");
    }
}
