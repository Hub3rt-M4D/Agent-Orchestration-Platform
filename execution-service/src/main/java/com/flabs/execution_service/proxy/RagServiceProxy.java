package com.flabs.execution_service.proxy;

import java.util.List;
import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Feign client for rag-service's internal retrieval API.
 *
 * <p>Workflow execution runs in a system context (no end-user JWT), so it
 * cannot use the api-gateway's JWT&rarr;X-User-* path. Instead it calls
 * rag-service directly on the internal network and asserts identity itself:
 *
 * <ul>
 *   <li>{@code X-Internal-Gateway-Token} proves the request is a trusted
 *       internal caller (must match rag-service's {@code GATEWAY_SHARED_TOKEN});</li>
 *   <li>{@code X-User-*} carry the scope the RAG node is permitted to search.</li>
 * </ul>
 *
 * rag-service is not reachable from outside the platform, so this internal
 * path never crosses the trust boundary the gateway guards for end users.
 */
@FeignClient(name = "rag-service", url = "${rag-service.url:}")
public interface RagServiceProxy {

    @PostMapping("/v1/retrieve")
    RetrieveResponse retrieve(
            @RequestHeader("X-Internal-Gateway-Token") String gatewayToken,
            @RequestHeader("X-User-Office") String office,
            @RequestHeader("X-User-Department") String department,
            @RequestHeader("X-User-Max-Classification") String maxClassification,
            @RequestHeader(value = "X-User-Groups", required = false) String groups,
            @RequestBody RetrieveBody body);

    /** Request body for POST /v1/retrieve. Null fields fall back to rag-service defaults. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record RetrieveBody(
            String query,
            @JsonProperty("top_k") Integer topK,
            @JsonProperty("similarity_threshold") Double similarityThreshold,
            @JsonProperty("max_context_tokens") Integer maxContextTokens) {
    }

    record RetrieveResponse(
            List<Chunk> chunks,
            @JsonProperty("chunks_returned") int chunksReturned,
            @JsonProperty("context_tokens") int contextTokens,
            @JsonProperty("embedding_tokens") int embeddingTokens) {
    }

    record Chunk(
            @JsonProperty("chunk_id") String chunkId,
            @JsonProperty("document_id") String documentId,
            String content,
            double score,
            @JsonProperty("chunk_index") int chunkIndex,
            Map<String, Object> extra) {
    }
}
