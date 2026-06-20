package com.flabs.admin_service.access.exceptions;

import java.util.UUID;

import com.flabs.admin_service.shared.exceptions.ResourceNotFoundException;

public class DepartmentNotFoundException extends ResourceNotFoundException {

    public DepartmentNotFoundException(UUID id) {
        super("Department", id, "DEPARTMENT_NOT_FOUND");
    }
}
