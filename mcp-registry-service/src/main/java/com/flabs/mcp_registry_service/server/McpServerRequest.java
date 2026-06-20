package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record McpServerRequest(
        @NotBlank String name,
        String description,
        @NotNull TransportType transportType,
        String url,
        String command,
        List<String> args,
        String authHeaderName,
        String authSecretKey,
        UUID createdBy) {
}
