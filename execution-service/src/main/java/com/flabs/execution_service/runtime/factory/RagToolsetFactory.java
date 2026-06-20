package com.flabs.execution_service.runtime.factory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.executor.RagExecutor;
import com.flabs.execution_service.runtime.tool.RagSearchTool;
import com.flabs.execution_service.runtime.tool.RagToolset;
import com.google.adk.tools.BaseTool;
import com.google.adk.tools.BaseToolset;

/**
 * Builds {@link RagToolset}s from the RAG nodes attached to an AI node, so the
 * LLM can call retrieval as a tool. Mirrors {@code McpToolsetFactory}.
 */
public final class RagToolsetFactory {

    private static final String TOOL_NAME = "buscar_documentos";

    private final RagExecutor ragExecutor;

    public RagToolsetFactory(RagExecutor ragExecutor) {
        this.ragExecutor = ragExecutor;
    }

    public List<BaseToolset> buildToolsets(List<NodeSpecs.RagToolSpec> specs, Duration timeout) {
        if (specs == null || specs.isEmpty() || ragExecutor == null) {
            return List.of();
        }
        List<BaseTool> tools = new ArrayList<>();
        for (int i = 0; i < specs.size(); i++) {
            NodeSpecs.RagToolSpec spec = specs.get(i);
            // Unique tool name when more than one RAG node is attached.
            String name = specs.size() == 1 ? TOOL_NAME : TOOL_NAME + "_" + (i + 1);
            tools.add(new RagSearchTool(name, ragExecutor, spec, nodeId(spec), timeout));
        }
        return List.of(new RagToolset(tools));
    }

    private UUID nodeId(NodeSpecs.RagToolSpec spec) {
        if (spec.nodeId() == null || spec.nodeId().isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(spec.nodeId());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
