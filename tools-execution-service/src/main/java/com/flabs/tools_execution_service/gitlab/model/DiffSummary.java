package com.flabs.tools_execution_service.gitlab.model;

public record DiffSummary(
        String oldPath,
        String newPath,
        String diff,
        boolean isNew,
        boolean isDeleted,
        boolean isRenamed) {
}
