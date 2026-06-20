package com.flabs.workflow_service.node.domain.model;

import java.util.Map;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;

/**
 * Deterministic workflow step that invokes tools through tools-execution-service.
 * MCP tool attachments for AI nodes are represented by TOOL_NODE.
 */
public class InternalToolNode extends Node {

    private final String application;
    private final String toolName;
    private final Map<String, Object> inputMapping;
    private final Map<String, Object> outputMapping;
    private final String outputKey;

    public InternalToolNode(NodeFields fields, String application, String toolName,
            Map<String, Object> inputMapping, Map<String, Object> outputMapping, String outputKey) {
        super(NodeType.INTERNAL_TOOL_NODE, fields);
        this.application = application;
        this.toolName = toolName;
        this.inputMapping = inputMapping;
        this.outputMapping = outputMapping;
        this.outputKey = outputKey == null || outputKey.isBlank() ? "tool.output" : outputKey;
    }

    public String getApplication() { return application; }
    public String getToolName() { return toolName; }
    public Map<String, Object> getInputMapping() { return inputMapping; }
    public Map<String, Object> getOutputMapping() { return outputMapping; }
    public String getOutputKey() { return outputKey; }
}
