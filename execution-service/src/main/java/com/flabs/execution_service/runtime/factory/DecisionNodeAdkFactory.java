package com.flabs.execution_service.runtime.factory;

import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.DecisionNodeAgent;
import com.flabs.execution_service.runtime.executor.DecisionEvaluator;
import com.google.adk.agents.BaseAgent;

public final class DecisionNodeAdkFactory implements CompiledNodeAdkFactory {

    private final DecisionEvaluator decisionEvaluator;

    public DecisionNodeAdkFactory(DecisionEvaluator decisionEvaluator) {
        this.decisionEvaluator = Objects.requireNonNull(decisionEvaluator, "decisionEvaluator is required");
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.DECISION_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        return new DecisionNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                context.spec(node, NodeSpecs.DecisionNodeSpec.class),
                decisionEvaluator);
    }
}

