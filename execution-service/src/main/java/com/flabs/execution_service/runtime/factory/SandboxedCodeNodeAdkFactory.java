package com.flabs.execution_service.runtime.factory;

import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.SandboxedCodeNodeAgent;
import com.flabs.execution_service.runtime.executor.SandboxExecutor;
import com.google.adk.agents.BaseAgent;

public final class SandboxedCodeNodeAdkFactory implements CompiledNodeAdkFactory {

    private final SandboxExecutor sandboxExecutor;

    public SandboxedCodeNodeAdkFactory(SandboxExecutor sandboxExecutor) {
        this.sandboxExecutor = Objects.requireNonNull(sandboxExecutor, "sandboxExecutor is required");
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.CODE_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new SandboxedCodeNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.CodeNodeSpec.class),
                sandboxExecutor);
    }
}

