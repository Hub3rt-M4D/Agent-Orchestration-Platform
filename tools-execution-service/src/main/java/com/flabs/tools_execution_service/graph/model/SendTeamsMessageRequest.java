package com.flabs.tools_execution_service.graph.model;

public record SendTeamsMessageRequest(
        String content,
        boolean htmlContent) {
}
