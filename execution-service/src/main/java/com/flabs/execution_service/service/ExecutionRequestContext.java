package com.flabs.execution_service.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record ExecutionRequestContext(
        String userMessage,
        String userId,
        String sessionId,
        String workflowName,
        Map<String, Object> initialState) {

    public ExecutionRequestContext {
        initialState = initialState == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(initialState));
    }
}
