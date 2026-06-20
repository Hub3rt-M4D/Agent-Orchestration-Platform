package com.flabs.execution_service.runtime.factory;

import java.util.List;
import java.util.Objects;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import com.google.adk.tools.BaseToolset;

public final class ToolNodeAdkFactory implements CompiledNodeAdkFactory {

    private final McpToolsetFactory mcpToolsetFactory;
    private final String defaultModel;

    public ToolNodeAdkFactory(McpToolsetFactory mcpToolsetFactory, String defaultModel) {
        this.mcpToolsetFactory = Objects.requireNonNull(mcpToolsetFactory, "mcpToolsetFactory is required");
        this.defaultModel = defaultModel;
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.TOOL_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        NodeSpecs.ToolNodeSpec spec = context.spec(node, NodeSpecs.ToolNodeSpec.class);

        List<BaseToolset> toolsets = mcpToolsetFactory.buildToolsets(spec);

        LlmAgent.Builder builder = LlmAgent.builder()
                .name(context.agentName(node))
                .description(context.agentDescription(node))
                .instruction(spec.instructions() != null ? spec.instructions() : "")
                .model(resolveModel(spec));

        if (!toolsets.isEmpty()) {
            builder.tools(toolsets);
        }

        if (spec.outputKey() != null && !spec.outputKey().isBlank()) {
            builder.outputKey(spec.outputKey());
        }

        return builder.build();
    }

    private String resolveModel(NodeSpecs.ToolNodeSpec spec) {
        if (spec.model() != null && !spec.model().isBlank()) {
            return spec.model();
        }
        if (defaultModel != null && !defaultModel.isBlank()) {
            return defaultModel;
        }
        throw new IllegalStateException("TOOL_NODE model is required");
    }
}
