package com.flabs.admin_service.access.exceptions;

import com.flabs.admin_service.shared.exceptions.ConflictException;

public class DepartmentConflictException extends ConflictException {

    public DepartmentConflictException(String code) {
        super(String.format("Department with code '%s' already exists", code), "DEPARTMENT_ALREADY_EXISTS");
    }
}
