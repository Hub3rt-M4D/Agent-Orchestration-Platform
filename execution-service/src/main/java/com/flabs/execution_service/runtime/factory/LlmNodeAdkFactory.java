package com.flabs.execution_service.runtime.factory;

import java.util.ArrayList;
import java.util.List;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.agent.LlmWorkflowNodeAgent;
import com.google.adk.agents.BaseAgent;
import com.google.adk.tools.BaseToolset;

public final class LlmNodeAdkFactory implements CompiledNodeAdkFactory {

    private final String defaultLlmModel;
    private final McpToolsetFactory mcpToolsetFactory;
    private final RagToolsetFactory ragToolsetFactory;

    public LlmNodeAdkFactory(String defaultLlmModel) {
        this(defaultLlmModel, null, null);
    }

    public LlmNodeAdkFactory(String defaultLlmModel, McpToolsetFactory mcpToolsetFactory) {
        this(defaultLlmModel, mcpToolsetFactory, null);
    }

    public LlmNodeAdkFactory(
            String defaultLlmModel,
            McpToolsetFactory mcpToolsetFactory,
            RagToolsetFactory ragToolsetFactory) {
        this.defaultLlmModel = defaultLlmModel;
        this.mcpToolsetFactory = mcpToolsetFactory;
        this.ragToolsetFactory = ragToolsetFactory;
    }

    @Override
    public CompiledNodeType nodeType() {
        return CompiledNodeType.AI_NODE;
    }

    @Override
    public BaseAgent create(CompiledNode node, NodeAgentFactoryContext context) {
        NodeSpecs.LlmNodeSpec llmSpec = context.spec(node, NodeSpecs.LlmNodeSpec.class);
        String outputKey = llmSpec.outputKey();
        List<BaseToolset> toolsets = new ArrayList<>();
        if (llmSpec.useTools() && mcpToolsetFactory != null) {
            toolsets.addAll(mcpToolsetFactory.buildToolsets(llmSpec.toolNodes()));
        }
        if (ragToolsetFactory != null) {
            toolsets.addAll(ragToolsetFactory.buildToolsets(llmSpec.ragToolNodes(), node.timeoutDuration()));
        }
        return new LlmWorkflowNodeAgent(
                context.agentName(node),
                context.agentDescription(node),
                node.id(),
                node.timeoutDuration(),
                resolveLlmModel(llmSpec),
                instructionsWithToolGuidance(llmSpec),
                outputKey,
                toolsets);
    }

    private String resolveLlmModel(NodeSpecs.LlmNodeSpec llmSpec) {
        if (llmSpec.model() != null && !llmSpec.model().isBlank()) {
            return llmSpec.model();
        }
        if (defaultLlmModel != null && !defaultLlmModel.isBlank()) {
            return defaultLlmModel;
        }
        throw new IllegalStateException("AI node model is required");
    }

    private String instructionsWithToolGuidance(NodeSpecs.LlmNodeSpec llmSpec) {
        StringBuilder result = new StringBuilder(llmSpec.instructions() == null ? "" : llmSpec.instructions());

        List<String> toolGuidance = llmSpec.toolNodes().stream()
                .flatMap(toolNode -> toolGuidance(toolNode).stream())
                .distinct()
                .toList();
        if (!toolGuidance.isEmpty()) {
            if (!result.isEmpty()) {
                result.append("\n\n");
            }
            result.append("Herramientas MCP disponibles:\n- ")
                    .append(String.join("\n- ", toolGuidance))
                    .append("\n\nCuando una tarea pueda resolverse con una herramienta MCP disponible, invocala como tool del agente. ")
                    .append("No respondas solo con comandos shell locales como plan de accion.");
        }

        if (!llmSpec.ragToolNodes().isEmpty()) {
            if (!result.isEmpty()) {
                result.append("\n\n");
            }
            result.append("Tienes la herramienta 'buscar_documentos' para consultar los documentos almacenados. ")
                    .append("Úsala cuando necesites información de los documentos para responder; ")
                    .append("formula una consulta concisa y responde con base en el contexto recuperado.");
        }

        return result.toString();
    }

    private List<String> toolGuidance(NodeSpecs.ToolNodeSpec toolNode) {
        List<String> guidance = new ArrayList<>();
        if (toolNode.instructions() != null && !toolNode.instructions().isBlank()) {
            guidance.add(toolNode.instructions());
        }
        toolNode.toolNamesByServer().forEach((serverId, toolNames) -> toolNames.stream()
                .filter(toolName -> toolName != null && !toolName.isBlank())
                .map(toolName -> toolName + " (server " + serverId + ")")
                .forEach(guidance::add));
        if (guidance.isEmpty() && !toolNode.serverIds().isEmpty()) {
            toolNode.serverIds().stream()
                    .map(serverId -> "Servidor MCP " + serverId + " con herramientas publicadas por el servidor")
                    .forEach(guidance::add);
        }
        return guidance;
    }
}
