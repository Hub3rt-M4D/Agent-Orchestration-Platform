package com.flabs.execution_service.runtime.factory;

import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.InternalToolNodeAgent;
import com.flabs.execution_service.runtime.executor.ToolExecutor;
import com.google.adk.agents.BaseAgent;

public final class InternalToolNodeAdkFactory implements CompiledNodeAdkFactory {

    private final ToolExecutor toolExecutor;

    public InternalToolNodeAdkFactory(ToolExecutor toolExecutor) {
        this.toolExecutor = Objects.requireNonNull(toolExecutor, "toolExecutor is required");
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.INTERNAL_TOOL_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new InternalToolNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.InternalToolNodeSpec.class),
                toolExecutor);
    }
}
