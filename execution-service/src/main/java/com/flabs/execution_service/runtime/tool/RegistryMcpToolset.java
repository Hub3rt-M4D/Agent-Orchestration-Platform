package com.flabs.execution_service.runtime.tool;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.flabs.execution_service.proxy.McpRegistryProxy;
import com.google.adk.agents.ReadonlyContext;
import com.google.adk.tools.BaseTool;
import com.google.adk.tools.BaseToolset;

import io.reactivex.rxjava3.core.Flowable;

public final class RegistryMcpToolset implements BaseToolset {

    private final McpRegistryProxy mcpRegistryProxy;
    private final UUID serverId;
    private final String serverName;
    private final List<String> selectedToolNames;

    public RegistryMcpToolset(
            McpRegistryProxy mcpRegistryProxy,
            UUID serverId,
            String serverName,
            List<String> selectedToolNames) {
        this.mcpRegistryProxy = mcpRegistryProxy;
        this.serverId = serverId;
        this.serverName = serverName == null ? "MCP" : serverName;
        this.selectedToolNames = selectedToolNames == null ? List.of() : List.copyOf(selectedToolNames);
    }

    @Override
    public Flowable<BaseTool> getTools(ReadonlyContext readonlyContext) {
        return Flowable.defer(() -> Flowable.fromIterable(loadTools()));
    }

    private List<BaseTool> loadTools() {
        List<McpRegistryProxy.McpToolRecord> discovered = selectedToolNames.isEmpty()
                ? discoverTools()
                : List.of();
        Map<String, McpRegistryProxy.McpToolRecord> discoveredByName = discovered.stream()
                .collect(Collectors.toMap(
                        McpRegistryProxy.McpToolRecord::name,
                        Function.identity(),
                        (left, ignored) -> left,
                        LinkedHashMap::new));

        List<String> toolNames = selectedToolNames.isEmpty()
                ? new ArrayList<>(discoveredByName.keySet())
                : selectedToolNames;

        Set<String> uniqueNames = new LinkedHashSet<>(toolNames);
        return uniqueNames.stream()
                .filter(name -> name != null && !name.isBlank())
                .map(name -> tool(name, discoveredByName.get(name)))
                .toList();
    }

    private List<McpRegistryProxy.McpToolRecord> discoverTools() {
        try {
            List<McpRegistryProxy.McpToolRecord> tools = mcpRegistryProxy.discoverTools(serverId);
            return tools == null ? List.of() : tools;
        } catch (RuntimeException ex) {
            if (selectedToolNames.isEmpty()) {
                throw ex;
            }
            return List.of();
        }
    }

    private BaseTool tool(String name, McpRegistryProxy.McpToolRecord discovered) {
        String description = discovered != null && discovered.description() != null
                ? discovered.description()
                : "Herramienta MCP " + name + " del servidor " + serverName + ".";
        Map<String, Object> schema = McpToolSchemas.schemaFor(name, schemaMap(discovered));
        return new RegistryMcpTool(mcpRegistryProxy, serverId, name, description, schema);
    }

    private Map<String, Object> schemaMap(McpRegistryProxy.McpToolRecord discovered) {
        if (discovered == null || discovered.inputSchema() == null) {
            return Map.of();
        }
        McpRegistryProxy.InputSchema inputSchema = discovered.inputSchema();
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", inputSchema.type() == null || inputSchema.type().isBlank()
                ? "object"
                : inputSchema.type());
        schema.put("properties", inputSchema.properties() == null ? Map.of() : inputSchema.properties());
        schema.put("required", inputSchema.required() == null ? List.of() : inputSchema.required());
        return schema;
    }

    @Override
    public void close() {
        // The mcp-registry-service owns MCP sessions for this toolset.
    }
}
