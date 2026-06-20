package com.flabs.workflow_service.node.domain.model;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AiNode extends Node {
    @NotNull
    private final UUID modelId;
    @Size(max = 10000)
    private final String promptTemplate;
    @Min(0) @Max(100)
    private final int temperature; // percentage (0-100)
    @Min(0) @Max(100)
    private final int topP;
    @Min(1) @Max(1000000000) //TODO determinar max de tokens
    private final int maxTokens;
    @Min(0) @Max(100)
    private final int frequencyPenalty; // percentage (0-100)
    @Min(0) @Max(100)
    private final int presencePenalty;  // percentage (0-100)
    private final Map<String, Object> outputSchema;
    private final boolean forceStructure;
    private final boolean useTools;
    private final boolean useMemory;
    private final String outputKey;

    public AiNode(
            NodeFields fields,
            UUID modelId,
            String promptTemplate,
            int temperature,
            int topP,
            int maxTokens,
            int frequencyPenalty,
            int presencePenalty,
            Map<String, Object> outputSchema,
            boolean forceStructure,
            boolean useTools,
            boolean useMemory,
            String outputKey) {
        super(NodeType.AI_NODE, fields);

        this.modelId = modelId;
        this.promptTemplate = promptTemplate;
        this.temperature = temperature;
        this.topP = topP;
        this.maxTokens = maxTokens;
        this.frequencyPenalty = frequencyPenalty;
        this.presencePenalty = presencePenalty;
        this.outputSchema = outputSchema;
        this.forceStructure = forceStructure;
        this.useTools = useTools;
        this.useMemory = useMemory;
        this.outputKey = outputKey;
    }

    public UUID getModelId() {
        return modelId;
    }

    public String getPromptTemplate() {
        return promptTemplate;
    }

    public int getTemperature() {
        return temperature;
    }

    public int getTopP() {
        return topP;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public int getFrequencyPenalty() {
        return frequencyPenalty;
    }

    public int getPresencePenalty() {
        return presencePenalty;
    }

    public Map<String, Object> getOutputSchema() {
        return outputSchema;
    }

    public boolean isForceStructure() {
        return forceStructure;
    }

    public boolean isUseTools() {
        return useTools;
    }

    public boolean isUseMemory() {
        return useMemory;
    }

    public String getOutputKey() {
        return outputKey;
    }
}
