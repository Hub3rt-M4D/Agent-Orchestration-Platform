package com.flabs.execution_service.model.workflow;

/*
Implementation based on google ADK sequential workflow agent parameters
For more information or further reference, check the ADK java documentation:
https://adk.dev/agents/workflow-agents/sequential-agents/#full-example-code-development-pipeline
*/
import java.util.List;

import com.google.adk.agents.BaseAgent;

public class SequentialWorkflow {

    private String name;
    private String description;
    private List<BaseAgent> subAgents;

    public SequentialWorkflow(String name,
            String description,
            List<BaseAgent> subAgents) {
        super();
        this.name = name;
        this.description = description;
        this.subAgents = subAgents;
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
}
