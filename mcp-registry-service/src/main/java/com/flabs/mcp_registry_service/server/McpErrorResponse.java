package com.flabs.mcp_registry_service.server;

import java.time.Instant;

public record McpErrorResponse(
        String error,
        String message,
        int status,
        Instant timestamp) {

    public static McpErrorResponse of(String error, String message, int status) {
        return new McpErrorResponse(error, message, status, Instant.now());
    }
}
