package com.flabs.execution_service.runtime.executor;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

public interface RagExecutor {

    RagResult retrieve(RagRequest request) throws Exception;

    record RagRequest(
            UUID nodeId,
            String query,
            int topK,
            int similarityThreshold,
            String reranker,
            int chunkOverlap,
            Map<String, Object> scopePermissions,
            Duration timeout) {
    }

    record RagResult(
            boolean success,
            Object output,
            String errorMessage,
            long durationMillis,
            Map<String, Object> metadata) {
    }
}
