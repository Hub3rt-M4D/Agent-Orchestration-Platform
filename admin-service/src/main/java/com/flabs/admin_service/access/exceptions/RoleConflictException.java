package com.flabs.admin_service.access.exceptions;

import com.flabs.admin_service.shared.exceptions.ConflictException;

public class RoleConflictException extends ConflictException {

    public RoleConflictException(String code) {
        super(String.format("Role with code '%s' already exists", code), "ROLE_ALREADY_EXISTS");
    }
}
