package com.flabs.execution_service.runtime.executor;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

public interface ToolExecutor {

    ToolResult execute(ToolRequest request) throws Exception;

    record ToolRequest(
            UUID nodeId,
            String application,
            String toolName,
            Map<String, Object> arguments,
            Duration timeout) {
    }

    record ToolResult(
            boolean success,
            Object output,
            String errorMessage,
            long durationMillis,
            Map<String, Object> metadata) {
    }
}
