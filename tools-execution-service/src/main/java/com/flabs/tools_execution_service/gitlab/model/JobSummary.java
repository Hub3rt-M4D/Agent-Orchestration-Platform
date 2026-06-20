package com.flabs.tools_execution_service.gitlab.model;

public record JobSummary(
        Long id,
        String name,
        String status,
        String stage,
        String webUrl,
        String createdAt) {
}
