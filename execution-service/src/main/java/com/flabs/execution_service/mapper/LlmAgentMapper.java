package com.flabs.execution_service.mapper;

public class LlmAgentMapper {
    private String name;
    private String description;
    private String model;
    private String instructions;

    public LlmAgentMapper(String name,
            String description,
            String model,
            String instructions) {
        this.name = name;
        this.description = description;
        this.instructions = instructions;
        this.model = model;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return this.description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getModel() {
        return this.model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getInstructions() {
        return this.instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }
}
