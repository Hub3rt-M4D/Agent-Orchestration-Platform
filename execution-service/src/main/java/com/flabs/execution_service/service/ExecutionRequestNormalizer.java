package com.flabs.execution_service.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.execution_service.config.ExecutionProperties;
import com.flabs.execution_service.model.WorkflowExecutionRequest;

@Component
public class ExecutionRequestNormalizer {

    private final ExecutionProperties properties;

    public ExecutionRequestNormalizer(ExecutionProperties properties) {
        this.properties = properties;
    }

    public ExecutionRequestContext normalize(WorkflowExecutionRequest request) {
        WorkflowExecutionRequest safeRequest = request == null ? new WorkflowExecutionRequest() : request;
        return new ExecutionRequestContext(
                safeRequest.getUserMessage(),
                valueOrDefault(safeRequest.getUserId(), properties.getDefaults().getUserId()),
                valueOrDefault(safeRequest.getSessionId(), newSessionId()),
                safeRequest.getWorkflowName(),
                safeRequest.getInitialState());
    }

    private String newSessionId() {
        String prefix = properties.getDefaults().getSessionIdPrefix();
        if (prefix == null || prefix.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return prefix + "-" + UUID.randomUUID();
    }

    private String valueOrDefault(String value, String defaultValue) {
        if (value != null && !value.isBlank()) {
            return value;
        }
        if (defaultValue != null && !defaultValue.isBlank()) {
            return defaultValue;
        }
        throw new IllegalStateException("Execution request default is not configured");
    }
}
