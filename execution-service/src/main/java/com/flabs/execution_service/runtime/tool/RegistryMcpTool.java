package com.flabs.execution_service.runtime.tool;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.flabs.execution_service.proxy.McpRegistryProxy;
import com.google.adk.tools.BaseTool;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.FunctionDeclaration;

import io.reactivex.rxjava3.core.Single;

public final class RegistryMcpTool extends BaseTool {

    private final McpRegistryProxy mcpRegistryProxy;
    private final UUID serverId;
    private final Map<String, Object> inputSchema;

    RegistryMcpTool(
            McpRegistryProxy mcpRegistryProxy,
            UUID serverId,
            String name,
            String description,
            Map<String, Object> inputSchema) {
        super(name, description == null ? "" : description);
        this.mcpRegistryProxy = mcpRegistryProxy;
        this.serverId = serverId;
        this.inputSchema = inputSchema == null ? Map.of("type", "object", "properties", Map.of()) : Map.copyOf(inputSchema);
    }

    @Override
    public Optional<FunctionDeclaration> declaration() {
        return Optional.of(FunctionDeclaration.builder()
                .name(name())
                .description(description())
                .parametersJsonSchema(inputSchema)
                .build());
    }

    @Override
    public Single<Map<String, Object>> runAsync(Map<String, Object> args, ToolContext toolContext) {
        return Single.fromCallable(() -> {
            try {
                Map<String, Object> safeArgs = args == null ? Map.of() : args;
                String userId = toolContext == null ? null : toolContext.userId();
                String userRole = stateValue(toolContext, "__user.role", "USER");
                String userDepartment = stateValue(toolContext, "__user.department", "");
                Object result = userId == null || userId.isBlank()
                        ? mcpRegistryProxy.callTool(serverId, name(), safeArgs)
                        : mcpRegistryProxy.callUserTool(userId, userRole, userDepartment, serverId, name(), safeArgs);
                return normalizeResult(result);
            } catch (RuntimeException ex) {
                return Map.of(
                        "error", "MCP tool execution failed",
                        "tool", name(),
                        "message", ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
            }
        });
    }

    private String stateValue(ToolContext toolContext, String key, String defaultValue) {
        if (toolContext == null || toolContext.state() == null) {
            return defaultValue;
        }
        Object value = toolContext.state().get(key);
        return value == null || value.toString().isBlank() ? defaultValue : value.toString();
    }

    private Map<String, Object> normalizeResult(Object result) {
        if (result == null) {
            return Map.of();
        }
        if (result instanceof Map<?, ?> map) {
            Map<String, Object> normalized = new LinkedHashMap<>();
            map.forEach((key, value) -> normalized.put(String.valueOf(key), value));
            return normalized;
        }
        return Map.of("result", result);
    }
}
