package com.flabs.execution_service.runtime.factory;

import java.util.List;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.ParallelAgent;

public final class ParallelExecutionNodeAdkFactory implements CompiledNodeAdkFactory {

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.PARALLEL_EXECUTION_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        NodeSpecs.ParallelExecutionNodeSpec parallelSpec =
                context.spec(node, NodeSpecs.ParallelExecutionNodeSpec.class);
        List<BaseAgent> subAgents = context.createAgents(parallelSpec.executionNodes());

        return ParallelAgent.builder()
                .name(context.agentName(node))
                .description(context.agentDescription(node))
                .subAgents(subAgents)
                .build();
    }
}

