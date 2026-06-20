package com.flabs.tools_execution_service.graph.model;

public record TeamsMessageSummary(
        String id,
        String from,
        String body,
        boolean htmlBody,
        String createdDateTime) {
}
