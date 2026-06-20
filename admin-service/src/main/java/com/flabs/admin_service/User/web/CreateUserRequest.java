package com.flabs.admin_service.User.web;

import java.util.UUID;

import com.flabs.admin_service.User.domain.UserStatus;

public class CreateUserRequest {

    private String email;
    private String displayName;
    private UserStatus status;
    private UUID createdBy;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }
}
