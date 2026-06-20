package com.flabs.authorization_service.policy;

import java.util.Set;

public record AuthorizationRequest(
        String path,
        String method,
        String role,
        Set<String> authorities) {
}
