package com.flabs.tools_execution_service.gitlab.model;

public record UpdateMergeRequestRequest(
        String title,
        String description,
        String stateEvent) {
}
