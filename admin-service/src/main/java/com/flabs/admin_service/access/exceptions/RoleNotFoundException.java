package com.flabs.admin_service.access.exceptions;

import java.util.UUID;

import com.flabs.admin_service.shared.exceptions.ResourceNotFoundException;

public class RoleNotFoundException extends ResourceNotFoundException {

    public RoleNotFoundException(UUID id) {
        super("Role", id, "ROLE_NOT_FOUND");
    }
}
