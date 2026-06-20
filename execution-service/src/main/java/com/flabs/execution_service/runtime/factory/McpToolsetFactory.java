package com.flabs.execution_service.runtime.factory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.proxy.McpRegistryProxy;
import com.flabs.execution_service.proxy.VaultProxy;
import com.flabs.execution_service.runtime.tool.RegistryMcpToolset;
import com.google.adk.tools.BaseToolset;

public final class McpToolsetFactory {

    private static final Logger log = LoggerFactory.getLogger(McpToolsetFactory.class);

    private final McpRegistryProxy mcpRegistryProxy;
    private final VaultProxy vaultProxy;
    private final ObjectMapper objectMapper;

    public McpToolsetFactory(
            McpRegistryProxy mcpRegistryProxy,
            VaultProxy vaultProxy,
            ObjectMapper objectMapper) {
        this.mcpRegistryProxy = Objects.requireNonNull(mcpRegistryProxy, "mcpRegistryProxy is required");
        this.vaultProxy = Objects.requireNonNull(vaultProxy, "vaultProxy is required");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
    }

    public List<BaseToolset> buildToolsets(List<NodeSpecs.ToolNodeSpec> specs) {
        if (specs == null || specs.isEmpty()) {
            return List.of();
        }
        List<BaseToolset> toolsets = new ArrayList<>();
        for (NodeSpecs.ToolNodeSpec spec : specs) {
            toolsets.addAll(buildToolsets(spec));
        }
        return toolsets;
    }

    public List<BaseToolset> buildToolsets(NodeSpecs.ToolNodeSpec spec) {
        if (spec == null) {
            return List.of();
        }
        List<BaseToolset> toolsets = new ArrayList<>();
        for (UUID serverId : serverIds(spec)) {
            toolsets.add(buildMcpToolset(serverId, selectedToolNames(spec, serverId)));
        }
        return List.copyOf(toolsets);
    }

    private Set<UUID> serverIds(NodeSpecs.ToolNodeSpec spec) {
        Set<UUID> ids = new LinkedHashSet<>(spec.serverIds());
        spec.toolNamesByServer().keySet().forEach(serverId -> {
            try {
                ids.add(UUID.fromString(serverId));
            } catch (IllegalArgumentException ignored) {
                log.warn("Ignorando serverId MCP invalido en ToolNode: {}", serverId);
            }
        });
        return ids;
    }

    private List<String> selectedToolNames(NodeSpecs.ToolNodeSpec spec, UUID serverId) {
        return spec.toolNamesByServer()
                .getOrDefault(serverId.toString(), List.of())
                .stream()
                .filter(toolName -> toolName != null && !toolName.isBlank())
                .distinct()
                .toList();
    }

    private BaseToolset buildMcpToolset(UUID serverId, List<String> toolNames) {
        try {
            McpRegistryProxy.McpServerRecord server = mcpRegistryProxy.findById(serverId);
            if (server == null) {
                throw new IllegalStateException("MCP server not found");
            }
            if (server.status() != McpRegistryProxy.McpServerStatus.ACTIVE) {
                throw new IllegalStateException("MCP server is not active");
            }
            authorizationHeaders(server);

            return switch (server.transportType()) {
                case SSE -> {
                    requireUrl(server);
                    yield new RegistryMcpToolset(mcpRegistryProxy, server.id(), server.name(), toolNames);
                }
                case STREAMABLE_HTTP -> {
                    requireUrl(server);
                    yield new RegistryMcpToolset(mcpRegistryProxy, server.id(), server.name(), toolNames);
                }
                case STDIO -> throw new IllegalStateException(
                        "STDIO MCP servers are only supported by mcp-registry discovery, not workflow execution");
            };
        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo crear toolset MCP serverId=" + serverId
                            + " tools=" + toolNames + ": " + e.getMessage(),
                    e);
        }
    }

    private Map<String, Object> authorizationHeaders(McpRegistryProxy.McpServerRecord server) {
        if (isBlank(server.authHeaderName()) || isBlank(server.authSecretKey())) {
            return Map.of();
        }
        VaultProxy.SecretValue secret = vaultProxy.reveal(server.authSecretKey());
        if (secret == null || isBlank(secret.value())) {
            throw new IllegalStateException("MCP auth secret is empty for serverId=" + server.id());
        }
        return Map.of(server.authHeaderName(), headerValue(server.authHeaderName(), secret.value()));
    }

    private void requireUrl(McpRegistryProxy.McpServerRecord server) {
        if (isBlank(server.url())) {
            throw new IllegalStateException("MCP server URL is required for transport " + server.transportType());
        }
    }

    private String headerValue(String headerName, String secretValue) {
        if ("authorization".equalsIgnoreCase(headerName) && !secretValue.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return "Bearer " + secretValue;
        }
        return secretValue;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
