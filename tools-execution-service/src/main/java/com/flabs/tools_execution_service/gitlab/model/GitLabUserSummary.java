package com.flabs.tools_execution_service.gitlab.model;

public record GitLabUserSummary(
        Long id,
        String username,
        String name,
        String email,
        String webUrl,
        String avatarUrl) {
}
