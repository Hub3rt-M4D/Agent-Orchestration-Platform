package com.flabs.compile_service.model.compiled;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CompiledWorkflow(
        UUID compiledWorkflowId,
        UUID workflowId,
        int workflowVersion,
        String compilerVersion,
        String contractVersion,
        String sourceHash,
        UUID entryNodeId,
        Map<String, Object> trigger,
        List<UUID> executionOrder,
        List<CompiledNode> nodes,
        List<CompiledEdge> edges) {

    public CompiledWorkflow {
        trigger = trigger == null ? Map.of() : Map.copyOf(trigger);
        executionOrder = executionOrder == null ? List.of() : List.copyOf(executionOrder);
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        edges = edges == null ? List.of() : List.copyOf(edges);
    }
}
