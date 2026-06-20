package com.flabs.workflow_service.node.domain.model;

import java.util.Map;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TransformationType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TransformationNode extends Node {
    @NotNull
    private final TransformationType transformationType;
    @NotBlank @Size(min = 1, max = 10000)
    private final String expression;
    private final Map<String, Object> inputSchema;
    private final Map<String, Object> outputSchema;

    public TransformationNode(
            NodeFields fields,
            TransformationType transformationType,
            String expression,
            Map<String, Object> inputSchema,
            Map<String, Object> outputSchema) {
        super(NodeType.TRANSFORMATION_NODE, fields);

        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("expression is required");
        }

        this.transformationType = transformationType;
        this.expression = expression;
        this.inputSchema = inputSchema;
        this.outputSchema = outputSchema;
    }

    public TransformationType getTransformationType() {
        return transformationType;
    }

    public String getExpression() {
        return expression;
    }

    public Map<String, Object> getInputSchema() {
        return inputSchema;
    }

    public Map<String, Object> getOutputSchema() {
        return outputSchema;
    }
}
