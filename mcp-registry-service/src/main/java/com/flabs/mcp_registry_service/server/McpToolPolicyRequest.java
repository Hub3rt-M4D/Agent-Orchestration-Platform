package com.flabs.mcp_registry_service.server;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record McpToolPolicyRequest(
        String toolName,
        @NotNull McpPrincipalType principalType,
        @NotBlank String principalId,
        @NotNull McpPermission permission,
        Boolean enabled,
        UUID createdBy) {
}
