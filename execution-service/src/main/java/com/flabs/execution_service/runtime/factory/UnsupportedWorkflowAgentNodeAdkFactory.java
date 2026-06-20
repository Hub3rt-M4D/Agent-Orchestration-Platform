package com.flabs.execution_service.runtime.factory;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.runtime.agent.UnsupportedCompiledNodeAgent;
import com.google.adk.agents.BaseAgent;

public final class UnsupportedWorkflowAgentNodeAdkFactory implements CompiledNodeAdkFactory {

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.WORKFLOWAGENT_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new UnsupportedCompiledNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                "Workflow-agent nodes need a nested compiled workflow contract");
    }
}

