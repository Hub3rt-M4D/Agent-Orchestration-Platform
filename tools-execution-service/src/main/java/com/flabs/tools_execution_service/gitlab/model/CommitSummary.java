package com.flabs.tools_execution_service.gitlab.model;

public record CommitSummary(
        String id,
        String shortId,
        String title,
        String authorName,
        String createdAt,
        String webUrl,
        Integer statsAdditions,
        Integer statsDeletions,
        Integer statsTotal) {
}
