package com.flabs.execution_service.runtime.factory;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.TriggerNodeAgent;
import com.google.adk.agents.BaseAgent;

public final class TriggerNodeAdkFactory implements CompiledNodeAdkFactory {

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.TRIGGER_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new TriggerNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.TriggerNodeSpec.class));
    }
}

