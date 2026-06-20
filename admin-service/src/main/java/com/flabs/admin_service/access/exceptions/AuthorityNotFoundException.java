package com.flabs.admin_service.access.exceptions;

import java.util.UUID;

import com.flabs.admin_service.shared.exceptions.ResourceNotFoundException;

public class AuthorityNotFoundException extends ResourceNotFoundException {

    public AuthorityNotFoundException(UUID id) {
        super("Authority", id, "AUTHORITY_NOT_FOUND");
    }
}
