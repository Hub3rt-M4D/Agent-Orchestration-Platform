package com.flabs.admin_service.User.exceptions;

import com.flabs.admin_service.shared.exceptions.ConflictException;

public class UserConflictException extends ConflictException {

    public UserConflictException(String email) {
        super(String.format("User with email '%s' already exists", email), "USER_ALREADY_EXISTS");
    }
}
