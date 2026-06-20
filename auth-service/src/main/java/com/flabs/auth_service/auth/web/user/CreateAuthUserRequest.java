package com.flabs.auth_service.auth.web.user;

import java.util.Set;

public record CreateAuthUserRequest(
        String email,
        String displayName,
        String password,
        String role,
        String department,
        Set<String> authorities,
        Boolean active) {
}
