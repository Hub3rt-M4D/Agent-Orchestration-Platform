package com.flabs.mcp_registry_service.server;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.flabs.mcp_registry_service.proxy.VaultProxy;

public record UserMcpConnectionResponse(
        UUID serverId,
        String name,
        String description,
        TransportType transportType,
        String url,
        String command,
        List<String> args,
        McpServerStatus status,
        boolean connected,
        boolean personalConnection,
        boolean serviceConnection,
        String maskedValue,
        String accountDescription,
        LocalDateTime updatedAt) {

    static UserMcpConnectionResponse from(
            McpServerEntity server,
            VaultProxy.SecretResponse secret,
            boolean serviceConnection) {
        boolean personalConnection = secret != null;
        return new UserMcpConnectionResponse(
                server.getId(),
                server.getName(),
                server.getDescription(),
                server.getTransportType(),
                server.getUrl(),
                server.getCommand(),
                server.getArgs(),
                server.getStatus(),
                personalConnection || serviceConnection,
                personalConnection,
                serviceConnection,
                secret == null ? null : secret.maskedValue(),
                secret == null ? null : secret.description(),
                secret == null ? null : secret.updatedAt());
    }
}
