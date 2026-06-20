package com.flabs.tools_execution_service.gitlab.model;

import java.util.List;

public record IssueSummary(
        Long id,
        Long iid,
        String title,
        String description,
        String state,
        List<String> labels,
        String assignee,
        String author,
        String webUrl,
        String createdAt) {
}
