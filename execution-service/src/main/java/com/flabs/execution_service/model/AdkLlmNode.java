package com.flabs.execution_service.model;

/** Compiled representation of an AI_NODE, ready to be sent to the execution-service. */
public class AdkLlmNode {

    private String name;
    private String description;
    /** Model identifier string (e.g. "gemini-2.0-flash"). Currently set to modelId UUID until a model resolution layer is added. */
    private String model;
    /** The promptTemplate from the workflow node, used as the agent instruction. */
    private String instructions;
    private int temperature;
    private int topP;
    private int maxTokens;

    public AdkLlmNode() {}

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

    public int getTemperature() {
         return this.temperature; 
        }

    public void setTemperature(int temperature) { 
        this.temperature = temperature; 
    }

    public int getTopP() { 
        return this.topP; 
    }

    public void setTopP(int topP) { 
        this.topP = topP; 
    }

    public int getMaxTokens() { 
        return this.maxTokens; 
    }

    public void setMaxTokens(int maxTokens) { 
        this.maxTokens = maxTokens;
     }
}
