package com.flabs.execution_service.wrapper;

import com.flabs.execution_service.mapper.LlmAgentMapper;
import com.flabs.execution_service.model.workflow.LoopWorkflowAgent;
import com.flabs.execution_service.model.workflow.ParallelWorkflowAgent;
import com.flabs.execution_service.model.workflow.SequentialWorkflow;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import com.google.adk.agents.LoopAgent;
import com.google.adk.agents.ParallelAgent;
import com.google.adk.agents.SequentialAgent;

public class NodeWrapper {

    public static BaseAgent wrapLlmAgent(LlmAgentMapper agentMapper) {
        return LlmAgent.builder()
                .name(agentMapper.getName())
                .description(agentMapper.getDescription())
                .instruction(agentMapper.getInstructions())
                .model(agentMapper.getModel())
                .build();
    }

    public static SequentialAgent wrapSequentialAgent(SequentialWorkflow sequentialAgent) {
        return SequentialAgent.builder()
                .name(sequentialAgent.getName())
                .description(sequentialAgent.getDescription())
                .subAgents(sequentialAgent.getSubAgents())
                .build();
    }

    public static LoopAgent wrapLoopAgent(LoopWorkflowAgent loopAgent) {
        return LoopAgent.builder()
                .name(loopAgent.getName())
                .description(loopAgent.getDescription())
                .subAgents(loopAgent.getSubAgents())
                .build();
    }

    public static ParallelAgent wrapParallelAgent(ParallelWorkflowAgent parallelAgent) {
        return ParallelAgent.builder()
                .name(parallelAgent.getName())
                .description(parallelAgent.getDescription())
                .subAgents(parallelAgent.getSubAgents())
                .build();
    }

}
