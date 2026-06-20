package com.flabs.execution_service.runtime.factory;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.google.adk.agents.BaseAgent;

public final class NodeAgentFactoryContext {

    private final ObjectMapper objectMapper;
    private final Map<UUID, CompiledNode> nodesById;
    private final Function<CompiledNode, BaseAgent> agentCreator;

    NodeAgentFactoryContext(
            ObjectMapper objectMapper,
            Map<UUID, CompiledNode> nodesById,
            Function<CompiledNode, BaseAgent> agentCreator) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
        this.nodesById = Objects.requireNonNull(nodesById, "nodesById is required");
        this.agentCreator = Objects.requireNonNull(agentCreator, "agentCreator is required");
    }

    public <T> T spec(CompiledNode node, Class<T> type) {
        return objectMapper.convertValue(node.spec(), type);
    }

    public List<BaseAgent> createAgents(List<UUID> nodeIds) {
        return nodeIds.stream()
                .map(nodesById::get)
                .filter(Objects::nonNull)
                .map(agentCreator)
                .toList();
    }

    public String agentName(CompiledNode node) {
        return "node_" + node.type().name().toLowerCase() + "_" + node.id();
    }

    public String agentDescription(CompiledNode node) {
        return node.description() == null ? node.name() : node.description();
    }
}

