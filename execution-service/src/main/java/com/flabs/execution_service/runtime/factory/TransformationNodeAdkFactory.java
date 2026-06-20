package com.flabs.execution_service.runtime.factory;

import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.TransformationNodeAgent;
import com.flabs.execution_service.runtime.executor.TransformationExecutor;
import com.google.adk.agents.BaseAgent;

public final class TransformationNodeAdkFactory implements CompiledNodeAdkFactory {

    private final TransformationExecutor transformationExecutor;

    public TransformationNodeAdkFactory(TransformationExecutor transformationExecutor) {
        this.transformationExecutor = Objects.requireNonNull(
                transformationExecutor,
                "transformationExecutor is required");
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.TRANSFORMATION_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new TransformationNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.TransformationNodeSpec.class),
                transformationExecutor);
    }
}

