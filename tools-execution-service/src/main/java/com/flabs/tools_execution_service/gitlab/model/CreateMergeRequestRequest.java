package com.flabs.tools_execution_service.gitlab.model;

public record CreateMergeRequestRequest(
        String title,
        String description,
        String sourceBranch,
        String targetBranch,
        Long assigneeId,
        boolean removeSourceBranch) {
}
