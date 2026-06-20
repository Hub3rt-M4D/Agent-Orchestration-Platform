package com.flabs.mcp_registry_service.server;

import java.time.LocalDateTime;
import java.util.UUID;

public record McpToolPolicyResponse(
        UUID id,
        UUID serverId,
        String toolName,
        McpPrincipalType principalType,
        String principalId,
        McpPermission permission,
        boolean enabled,
        UUID createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    static McpToolPolicyResponse fromEntity(McpToolPolicyEntity entity) {
        return new McpToolPolicyResponse(
                entity.getId(),
                entity.getServer().getId(),
                entity.getToolName(),
                entity.getPrincipalType(),
                entity.getPrincipalId(),
                entity.getPermission(),
                entity.isEnabled(),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
