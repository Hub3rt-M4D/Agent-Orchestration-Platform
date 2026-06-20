package com.flabs.auth_service.auth.web.user;

import java.util.Set;

public record UpdateAuthUserRequest(
        String email,
        String displayName,
        String password,
        String role,
        String department,
        Set<String> authorities,
        Boolean active) {
}
