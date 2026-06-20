package com.flabs.workflow_service.node.domain.model;

import java.util.List;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ParallelExecutionNode extends Node {

    @NotNull
    @Size(min = 1, max = 10)
    private final List<UUID> executionNodes;

    public ParallelExecutionNode(NodeFields fields, List<UUID> executionNodes) {
        super(NodeType.PARALLEL_EXECUTION_NODE, fields);
        this.executionNodes = executionNodes;
    }

    public List<UUID> getExecutionNodes() {
        return executionNodes;
    }
}
