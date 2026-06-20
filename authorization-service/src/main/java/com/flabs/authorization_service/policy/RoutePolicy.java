package com.flabs.authorization_service.policy;

import java.util.Set;

public record RoutePolicy(
        String pathPrefix,
        Set<String> allowedRoles,
        Set<String> requiredAuthorities,
        String description) {
}
