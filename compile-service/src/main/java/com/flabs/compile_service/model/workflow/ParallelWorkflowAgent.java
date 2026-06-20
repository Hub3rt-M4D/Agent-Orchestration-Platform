package com.flabs.compile_service.model.workflow;

/*
Implementation based on google ADK parallel workflow agent parameters
For more information or further reference, check the ADK java documentation:
https://adk.dev/agents/workflow-agents/parallel-agents/#full-example-parallel-web-research
*/
import java.util.List;
import java.util.UUID;

public class ParallelWorkflowAgent {

    private String name;
    private String description;
    private List<UUID> subAgents;

    public ParallelWorkflowAgent(String name,
            String description,
            List<UUID> subAgents) {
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

    public List<UUID> getSubAgents() {
        return subAgents;
    }

    public void setSubAgents(List<UUID> subAgents) {
        this.subAgents = subAgents;
    }
}
