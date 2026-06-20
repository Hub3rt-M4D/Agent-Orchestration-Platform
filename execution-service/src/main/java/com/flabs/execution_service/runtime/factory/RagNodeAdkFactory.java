package com.flabs.execution_service.runtime.factory;

import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.RagNodeAgent;
import com.flabs.execution_service.runtime.executor.RagExecutor;
import com.google.adk.agents.BaseAgent;

public final class RagNodeAdkFactory implements CompiledNodeAdkFactory {

    private final RagExecutor ragExecutor;

    public RagNodeAdkFactory(RagExecutor ragExecutor) {
        this.ragExecutor = Objects.requireNonNull(ragExecutor, "ragExecutor is required");
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.RAG_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new RagNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.RagNodeSpec.class),
                ragExecutor);
    }
}

