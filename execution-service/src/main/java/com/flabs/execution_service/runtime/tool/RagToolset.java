package com.flabs.execution_service.runtime.tool;

import java.util.List;

import com.google.adk.agents.ReadonlyContext;
import com.google.adk.tools.BaseTool;
import com.google.adk.tools.BaseToolset;

import io.reactivex.rxjava3.core.Flowable;

/**
 * {@link BaseToolset} that publishes one or more {@link RagSearchTool}s to an
 * LLM agent — the RAG analogue of {@code RegistryMcpToolset}.
 */
public final class RagToolset implements BaseToolset {

    private final List<BaseTool> tools;

    public RagToolset(List<BaseTool> tools) {
        this.tools = tools == null ? List.of() : List.copyOf(tools);
    }

    @Override
    public Flowable<BaseTool> getTools(ReadonlyContext readonlyContext) {
        return Flowable.fromIterable(tools);
    }

    @Override
    public void close() {
        // Stateless: rag-service owns the retrieval lifecycle.
    }
}
