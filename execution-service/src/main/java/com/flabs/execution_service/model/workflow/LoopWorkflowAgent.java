package com.flabs.execution_service.model.workflow;

/*
Implementation based on google ADK loope workflow agent parameters
For more information or further reference, check the ADK java documentation:
https://adk.dev/agents/workflow-agents/loop-agents/#full-example-iterative-document-improvement
*/
import java.util.List;

import com.google.adk.agents.BaseAgent;

public class LoopWorkflowAgent {

    private String name;
    private String description;
    private List<BaseAgent> subAgents;
    private int maxIterations;

    public LoopWorkflowAgent(String name,
            String description,
            List<BaseAgent> subAgents,
            int maxIterations) {
        super();
        this.name = name;
        this.description = description;
        this.subAgents = subAgents;
        this.maxIterations = maxIterations;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<BaseAgent> getSubAgents() {
        return subAgents;
    }

    public void setSubAgents(List<BaseAgent> subAgents) {
        this.subAgents = subAgents;
    }

    public int getMaxIterations() {
        return this.maxIterations;
    }

    public void setMaxIterations(int maxIterations) {
        this.maxIterations = maxIterations;
    }
}
