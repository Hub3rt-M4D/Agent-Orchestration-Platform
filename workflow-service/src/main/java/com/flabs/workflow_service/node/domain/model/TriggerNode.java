package com.flabs.workflow_service.node.domain.model;

import java.util.Map;
import java.util.Objects;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TriggerType;

import jakarta.validation.constraints.NotNull;

public class TriggerNode extends Node {

    @NotNull
    private final TriggerType triggerType;
    private final Map<String, Object> config;

    public TriggerNode(NodeFields fields, TriggerType triggerType, Map<String, Object> config) {
        super(NodeType.TRIGGER_NODE, fields);
        this.triggerType = Objects.requireNonNull(triggerType, "triggerType is required");
        this.config = config;
    }

    public TriggerType getTriggerType() {
        return triggerType;
    }

    public Map<String, Object> getConfig() {
        return config;
    }
}
