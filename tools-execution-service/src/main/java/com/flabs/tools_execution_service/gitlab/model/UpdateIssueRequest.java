package com.flabs.tools_execution_service.gitlab.model;

import java.util.List;

public record UpdateIssueRequest(
        String title,
        String description,
        List<String> labels,
        List<Long> assigneeIds,
        String stateEvent) {
}
