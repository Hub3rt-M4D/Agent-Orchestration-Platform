package com.flabs.tools_execution_service.graph.model;

public record MessageSummary(
        String id,
        String subject,
        String from,
        String receivedDateTime,
        boolean isRead,
        String bodyPreview,
        String bodyContent) {
}
