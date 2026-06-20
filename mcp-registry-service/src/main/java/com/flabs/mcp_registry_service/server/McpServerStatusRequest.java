package com.flabs.mcp_registry_service.server;

import jakarta.validation.constraints.NotNull;

public record McpServerStatusRequest(@NotNull McpServerStatus status) {
}
