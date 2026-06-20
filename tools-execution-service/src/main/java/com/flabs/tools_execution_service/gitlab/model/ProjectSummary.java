package com.flabs.tools_execution_service.gitlab.model;

public record ProjectSummary(
        Long id,
        String name,
        String description,
        String webUrl,
        String defaultBranch,
        String visibility,
        String namespace) {
}
