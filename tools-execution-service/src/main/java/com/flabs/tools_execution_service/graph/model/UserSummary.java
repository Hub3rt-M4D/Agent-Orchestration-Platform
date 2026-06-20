package com.flabs.tools_execution_service.graph.model;

public record UserSummary(
        String id,
        String displayName,
        String email,
        String jobTitle,
        String department) {
}
