package com.flabs.tools_execution_service.gitlab.model;

public record BranchSummary(
        String name,
        boolean isProtected,
        boolean isDefault,
        String commitId,
        String commitMessage,
        String webUrl) {
}
