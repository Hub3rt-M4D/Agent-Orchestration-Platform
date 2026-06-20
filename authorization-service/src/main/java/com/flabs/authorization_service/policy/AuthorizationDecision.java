package com.flabs.authorization_service.policy;

public record AuthorizationDecision(
        boolean allowed,
        String policy,
        String reason) {
}
