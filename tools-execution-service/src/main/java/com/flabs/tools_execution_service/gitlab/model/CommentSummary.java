package com.flabs.tools_execution_service.gitlab.model;

public record CommentSummary(
        Long id,
        String body,
        String author,
        String createdAt) {
}
