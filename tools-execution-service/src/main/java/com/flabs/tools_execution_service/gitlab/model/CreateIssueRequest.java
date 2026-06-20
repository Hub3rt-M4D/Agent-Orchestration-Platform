package com.flabs.tools_execution_service.gitlab.model;

import java.util.List;

public record CreateIssueRequest(
        String title,
        String description,
        List<String> labels,
        List<Long> assigneeIds) {
}
