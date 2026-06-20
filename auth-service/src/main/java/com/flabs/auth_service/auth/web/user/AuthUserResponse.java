package com.flabs.auth_service.auth.web.user;

import java.util.List;
import java.util.UUID;

import com.flabs.auth_service.auth.persistence.entity.AuthUserEntity;

public record AuthUserResponse(
        UUID id,
        String email,
        String displayName,
        String role,
        String department,
        List<String> authorities,
        boolean active) {

    public static AuthUserResponse fromEntity(AuthUserEntity user) {
        return new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRoleCode(),
                user.getDepartmentCode(),
                user.getAuthorityCodes().stream().sorted().toList(),
                user.isActive());
    }
}
