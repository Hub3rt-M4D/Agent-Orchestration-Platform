package com.flabs.mcp_registry_service.server;

import jakarta.validation.constraints.NotBlank;

public record UserMcpConnectionRequest(
        @NotBlank String value,
        String description) {
}
