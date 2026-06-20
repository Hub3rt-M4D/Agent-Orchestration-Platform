package com.flabs.workflow_service.node.domain.model;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DecisionNode extends Node {
    @NotBlank @Size(min = 1, max = 5000)
    private final String expression;
    @NotBlank @Size(min = 2, max = 50)
    private final String mode;

    public DecisionNode(NodeFields fields, String expression, String mode) {
        super(NodeType.DECISION_NODE, fields);

        this.expression = expression;
        this.mode = mode;
    }

    public String getExpression() {
        return expression;
    }

    public String getMode() {
        return mode;
    }
}
