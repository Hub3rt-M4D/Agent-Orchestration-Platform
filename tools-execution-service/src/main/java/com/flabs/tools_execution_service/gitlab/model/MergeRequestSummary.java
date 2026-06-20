package com.flabs.tools_execution_service.gitlab.model;

public record MergeRequestSummary(
        Long id,
        Long iid,
        String title,
        String description,
        String state,
        String sourceBranch,
        String targetBranch,
        String author,
        String assignee,
        String webUrl,
        String createdAt) {
}
