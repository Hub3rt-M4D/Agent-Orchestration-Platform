package com.flabs.admin_service.User.exceptions;

import java.util.UUID;

import com.flabs.admin_service.shared.exceptions.ResourceNotFoundException;

public class UserNotFoundException extends ResourceNotFoundException {

    public UserNotFoundException(UUID id) {
        super("User", id, "USER_NOT_FOUND");
    }
}
