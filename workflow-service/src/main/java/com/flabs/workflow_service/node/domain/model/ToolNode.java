package com.flabs.workflow_service.node.domain.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;

/**
 * MCP tool attachment for an AI node. This is not a deterministic workflow step;
 * INTERNAL_TOOL_NODE owns deterministic calls through tools-execution-service.
 */
public class ToolNode extends Node {

    private final List<UUID> serverIds;
    private final Map<String, Object> toolNamesByServer;
    private final String model;
    private final String instructions;
    private final String outputKey;

    public ToolNode(NodeFields fields, List<UUID> serverIds, String model,
            String instructions, String outputKey, Map<String, Object> toolNamesByServer) {
        super(NodeType.TOOL_NODE, fields);
        this.serverIds = serverIds != null ? List.copyOf(serverIds) : List.of();
        this.toolNamesByServer = toolNamesByServer != null ? Map.copyOf(toolNamesByServer) : Map.of();
        this.model = model;
        this.instructions = instructions;
        this.outputKey = outputKey;
    }

    public List<UUID> getServerIds() { return serverIds; }
    public Map<String, Object> getToolNamesByServer() { return toolNamesByServer; }
    public String getModel() { return model; }
    public String getInstructions() { return instructions; }
    public String getOutputKey() { return outputKey; }
}
