package com.flabs.execution_service.runtime.executor;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import com.flabs.execution_service.model.compiled.SandboxPolicy;

public interface SandboxExecutor {

    ExecutionResult execute(ExecutionRequest request) throws Exception;

    record ExecutionRequest(
            UUID nodeId,
            String language,
            String content,
            Map<String, Object> inputs,
            Duration timeout,
            SandboxPolicy policy) {
    }

    record ExecutionResult(
            boolean success,
            Object output,
            String errorMessage,
            long durationMillis,
            Map<String, Object> metadata) {
    }
}
