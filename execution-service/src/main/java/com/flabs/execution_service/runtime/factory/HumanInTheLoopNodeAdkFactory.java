package com.flabs.execution_service.runtime.factory;

import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.HumanInTheLoopNodeAgent;
import com.flabs.execution_service.runtime.executor.HumanInputExecutor;
import com.google.adk.agents.BaseAgent;

public final class HumanInTheLoopNodeAdkFactory implements CompiledNodeAdkFactory {

    private final HumanInputExecutor humanInputExecutor;

    public HumanInTheLoopNodeAdkFactory(HumanInputExecutor humanInputExecutor) {
        this.humanInputExecutor = Objects.requireNonNull(
                humanInputExecutor,
                "humanInputExecutor is required");
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.HUMAN_IN_THE_LOOP_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new HumanInTheLoopNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.HumanInTheLoopNodeSpec.class),
                humanInputExecutor);
    }
}

