package com.flabs.execution_service.runtime.executor;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TransformationExecutor {

    TransformationResult execute(TransformationRequest request) throws Exception;

    record TransformationRequest(
            UUID nodeId,
            String transformationType,
            String expression,
            Map<String, Object> inputs,
            Map<String, Object> inputSchema,
            Map<String, Object> outputSchema,
            Duration timeout) {
    }

    record TransformationResult(
            boolean success,
            Object output,
            String errorMessage,
            long durationMillis,
            List<String> warnings) {
    }
}
