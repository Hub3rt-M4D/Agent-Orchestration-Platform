package com.flabs.tools_execution_service.gitlab.model;

public record PipelineSummary(
        Long id,
        String status,
        String ref,
        String sha,
        String webUrl,
        String createdAt) {
}
