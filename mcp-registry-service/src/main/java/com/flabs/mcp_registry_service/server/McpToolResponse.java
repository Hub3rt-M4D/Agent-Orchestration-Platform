package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.spec.McpSchema;

public record McpToolResponse(
        String name,
        String description,
        InputSchema inputSchema) {

    static McpToolResponse fromMcpTool(McpSchema.Tool tool) {
        InputSchema schema = null;
        if (tool.inputSchema() != null) {
            schema = new InputSchema(
                    tool.inputSchema().type(),
                    tool.inputSchema().properties(),
                    tool.inputSchema().required());
        }
        return new McpToolResponse(tool.name(), tool.description(), schema);
    }

    public record InputSchema(
            String type,
            Map<String, Object> properties,
            List<String> required) {
    }
}
