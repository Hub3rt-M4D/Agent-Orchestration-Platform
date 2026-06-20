package com.flabs.mcp_registry_service.server;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record McpServerResponse(
        UUID id,
        String name,
        String description,
        TransportType transportType,
        String url,
        String command,
        List<String> args,
        String authHeaderName,
        String authSecretKey,
        McpServerStatus status,
        UUID createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    static McpServerResponse fromEntity(McpServerEntity e) {
        return new McpServerResponse(
                e.getId(),
                e.getName(),
                e.getDescription(),
                e.getTransportType(),
                e.getUrl(),
                e.getCommand(),
                e.getArgs(),
                e.getAuthHeaderName(),
                e.getAuthSecretKey(),
                e.getStatus(),
                e.getCreatedBy(),
                e.getCreatedAt(),
                e.getUpdatedAt());
    }
}
