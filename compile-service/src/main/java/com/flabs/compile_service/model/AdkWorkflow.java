package com.flabs.compile_service.model;

import java.util.List;
import java.util.UUID;

/** Represents a compiled workflow ready for execution-service to run. */
public class AdkWorkflow {

    private final UUID workflowId;
    private final List<AdkLlmNode> nodes;

    public AdkWorkflow(UUID workflowId, List<AdkLlmNode> nodes) {
        this.workflowId = workflowId;
        this.nodes = nodes;
    }

    public UUID getWorkflowId() {
        return workflowId;
    }

    public List<AdkLlmNode> getNodes() {
        return nodes;
    }
}
