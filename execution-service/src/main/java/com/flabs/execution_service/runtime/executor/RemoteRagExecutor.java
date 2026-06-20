package com.flabs.execution_service.runtime.executor;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.flabs.execution_service.proxy.RagServiceProxy;
import com.flabs.execution_service.proxy.RagServiceProxy.RetrieveBody;
import com.flabs.execution_service.proxy.RagServiceProxy.RetrieveResponse;

import feign.FeignException;

/**
 * RagExecutor backed by rag-service's /v1/retrieve endpoint.
 *
 * <p>Registered as a Spring {@code @Component}, so {@code ExecutionRuntimeConfig}
 * picks it up via {@code ObjectProvider<RagExecutor>} and uses it in place of
 * the {@code UnsupportedNodeExecutors} fallback.
 *
 * <p>Identity model (phase 1 — department-only isolation):
 * <ul>
 *   <li>{@code office=all}, {@code max-classification=restricted}, {@code groups=""}
 *       — neutral axes, matching what the api-gateway injects for interactive users;</li>
 *   <li>{@code department} is resolved from the node's {@code scopePermissions} and
 *       defaults to {@code "all"} (the global base) because workflow execution has
 *       no end-user identity. Honouring "department documents" / "user documents"
 *       for workflows requires propagating the triggering user's department into
 *       the execution context — a documented follow-up.</li>
 * </ul>
 */
@Component
public class RemoteRagExecutor implements RagExecutor {

    private static final Logger log = LoggerFactory.getLogger(RemoteRagExecutor.class);

    /** Matches the bank-wide ("all") base for both office and department.
     *  Office/department isolation is intentionally neutral in this phase —
     *  the only enforced authz axis is classification (see resolveClassification). */
    private static final String GLOBAL_SCOPE = "all";
    /** Conservative ceiling used when no role is propagated into the workflow
     *  state. Prevents accidental over-disclosure if something upstream omits
     *  the __user.role state field. ROLE-aware callers override this via
     *  scopePermissions["max_classification"]. */
    private static final String DEFAULT_CLASSIFICATION = "internal";

    private final RagServiceProxy ragProxy;
    private final String gatewayToken;

    public RemoteRagExecutor(
            RagServiceProxy ragProxy,
            @Value("${rag.gateway-token:}") String gatewayToken) {
        this.ragProxy = ragProxy;
        this.gatewayToken = gatewayToken == null ? "" : gatewayToken;
    }

    @Override
    public RagResult retrieve(RagRequest request) {
        long start = System.currentTimeMillis();
        String department = resolveDepartment(request.scopePermissions());
        String maxClassification = resolveClassification(request.scopePermissions());
        try {
            RetrieveBody body = new RetrieveBody(
                    request.query(),
                    request.topK() > 0 ? request.topK() : null,
                    // Node UI sends similarity as an integer percentage (e.g. 80);
                    // rag-service expects a 0..1 float. 0/unset → null → service default.
                    request.similarityThreshold() > 0 ? request.similarityThreshold() / 100.0 : null,
                    null);

            RetrieveResponse response = ragProxy.retrieve(
                    gatewayToken, GLOBAL_SCOPE, department, maxClassification, null, body);

            // Output is the concatenated chunk text so a downstream AI node can
            // drop it straight into its prompt via {{ inputs.<outputKey> }}.
            String context = response.chunks().stream()
                    .map(RagServiceProxy.Chunk::content)
                    .collect(Collectors.joining("\n\n"));
            return new RagResult(true, context, null, elapsed(start),
                    buildMetadata(response, department, maxClassification));
        } catch (Exception e) {
            String message = ragErrorMessage(e);
            log.warn(
                    "RAG retrieve failed (department='{}', maxClassification='{}'): {}",
                    department, maxClassification, message);
            return new RagResult(false, null, message, elapsed(start), Map.of());
        }
    }

    private Map<String, Object> buildMetadata(
            RetrieveResponse response, String department, String maxClassification) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("department", department);
        metadata.put("maxClassification", maxClassification);
        metadata.put("chunksReturned", response.chunksReturned());
        metadata.put("contextTokens", response.contextTokens());
        metadata.put("embeddingTokens", response.embeddingTokens());
        return metadata;
    }

    private String resolveDepartment(Map<String, Object> scopePermissions) {
        if (scopePermissions != null) {
            Object dept = scopePermissions.get("department");
            if (dept instanceof String s && !s.isBlank()) {
                return s.trim();
            }
        }
        // No end-user identity in workflow execution → default to the global base.
        return GLOBAL_SCOPE;
    }

    /**
     * Resolves the viewer's max-classification from the request's scope
     * permissions. Callers (RagSearchTool) populate {@code max_classification}
     * from the workflow's {@code __user.role} state. Missing/blank → conservative
     * default ({@code internal}) — never sees confidential or restricted.
     */
    private String resolveClassification(Map<String, Object> scopePermissions) {
        if (scopePermissions != null) {
            Object cls = scopePermissions.get("max_classification");
            if (cls instanceof String s && !s.isBlank()) {
                return s.trim().toLowerCase();
            }
        }
        return DEFAULT_CLASSIFICATION;
    }

    private long elapsed(long start) {
        return System.currentTimeMillis() - start;
    }

    private String ragErrorMessage(Exception error) {
        if (error instanceof FeignException feignException) {
            String body = feignException.contentUTF8();
            if (body != null && !body.isBlank()) {
                return "[" + feignException.status() + "] " + body;
            }
        }
        return error.getMessage();
    }
}
