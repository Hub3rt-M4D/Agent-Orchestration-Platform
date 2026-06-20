package com.flabs.execution_service.runtime.tool;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.flabs.execution_service.model.compiled.NodeSpecs;
import com.flabs.execution_service.runtime.executor.RagExecutor;
import com.google.adk.tools.BaseTool;
import com.google.adk.tools.ToolContext;
import com.google.genai.types.FunctionDeclaration;

import io.reactivex.rxjava3.core.Single;

/**
 * Exposes rag-service retrieval to an LLM agent as a callable tool.
 *
 * <p>The LLM decides when to search and supplies the {@code query}; this tool
 * calls {@link RagExecutor} with the RAG node's configured retrieval settings
 * and returns the retrieved context for the model to ground its answer on.
 * This is the agentic counterpart to the sequential {@code RAG_NODE}.
 */
public final class RagSearchTool extends BaseTool {

    private static final Map<String, Object> PARAMETERS = Map.of(
            "type", "object",
            "properties", Map.of(
                    "query", Map.of(
                            "type", "string",
                            "description", "La consulta de búsqueda en lenguaje natural.")),
            "required", List.of("query"));

    private final RagExecutor ragExecutor;
    private final NodeSpecs.RagToolSpec spec;
    private final UUID nodeId;
    private final Duration timeout;

    public RagSearchTool(
            String name,
            RagExecutor ragExecutor,
            NodeSpecs.RagToolSpec spec,
            UUID nodeId,
            Duration timeout) {
        super(name, "Busca contexto relevante en los documentos almacenados. "
                + "Úsala cuando necesites información de los documentos para responder.");
        this.ragExecutor = ragExecutor;
        this.spec = spec;
        this.nodeId = nodeId;
        this.timeout = timeout;
    }

    @Override
    public Optional<FunctionDeclaration> declaration() {
        return Optional.of(FunctionDeclaration.builder()
                .name(name())
                .description(description())
                .parametersJsonSchema(PARAMETERS)
                .build());
    }

    @Override
    public Single<Map<String, Object>> runAsync(Map<String, Object> args, ToolContext toolContext) {
        return Single.fromCallable(() -> {
            String query = args == null ? "" : String.valueOf(args.getOrDefault("query", ""));
            // Derive the viewer's classification ceiling from the role in the
            // workflow's initial state. This is the non-bypassable authz axis —
            // the LLM cannot widen its own clearance because the role is set
            // by trusted infra at workflow entry, not by tool arguments.
            String role = stateValue(toolContext, "__user.role", "");
            String maxClassification = classificationCeilingForRole(role);
            Map<String, Object> mergedScope = new LinkedHashMap<>(
                    spec.scopePermissions() == null ? Map.of() : spec.scopePermissions());
            mergedScope.put("max_classification", maxClassification);

            RagExecutor.RagRequest request = new RagExecutor.RagRequest(
                    nodeId,
                    query,
                    spec.topK(),
                    spec.similarityThreshold(),
                    spec.reranker(),
                    spec.chunkOverlap(),
                    mergedScope,
                    timeout);
            RagExecutor.RagResult result = ragExecutor.retrieve(request);
            Map<String, Object> response = new LinkedHashMap<>();
            if (result.success()) {
                Object output = result.output();
                response.put("context", output == null ? "" : output);
            } else {
                response.put("error", "rag_failed");
                response.put("message", result.errorMessage() == null ? "" : result.errorMessage());
            }
            return response;
        });
    }

    private String stateValue(ToolContext toolContext, String key, String defaultValue) {
        if (toolContext == null || toolContext.state() == null) {
            return defaultValue;
        }
        Object value = toolContext.state().get(key);
        return value == null || value.toString().isBlank() ? defaultValue : value.toString();
    }

    /**
     * Maps the JWT role into rag-service's classification ladder:
     * <ul>
     *   <li>ROLE_ADMIN → restricted (sees everything)</li>
     *   <li>ROLE_IT    → confidential (sees public + internal + confidential)</li>
     *   <li>ROLE_USER  → internal (sees public + internal)</li>
     * </ul>
     * Unknown / missing roles fall back to {@code internal} (most restrictive
     * non-empty floor — surfaces ingestion errors loudly without being a leak).
     */
    private String classificationCeilingForRole(String role) {
        if (role == null) {
            return "internal";
        }
        return switch (role.trim().toUpperCase()) {
            case "ROLE_ADMIN" -> "restricted";
            case "ROLE_IT" -> "confidential";
            default -> "internal";
        };
    }
}
