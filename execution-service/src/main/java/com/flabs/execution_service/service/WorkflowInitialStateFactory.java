package com.flabs.execution_service.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.flabs.execution_service.config.ExecutionProperties;

@Component
public class WorkflowInitialStateFactory {

    private final ExecutionProperties properties;

    public WorkflowInitialStateFactory(ExecutionProperties properties) {
        this.properties = properties;
    }

    public Map<String, Object> create(ExecutionRequestContext context) {
        Map<String, Object> state = new LinkedHashMap<>(context.initialState());
        seedUserMessage(state, context);
        applyConfiguredRoute(state);
        applyConfiguredDefaultOutput(state);
        return state;
    }

    /**
     * Expose the run's userMessage in session state under {@code user.message}.
     * ADK passes userMessage only as the input Content, so without this no node
     * (e.g. a RAG node) can read the user's question from state. putIfAbsent
     * leaves any explicit caller-provided value untouched.
     */
    private void seedUserMessage(Map<String, Object> state, ExecutionRequestContext context) {
        String message = context.userMessage();
        if (message != null && !message.isBlank()) {
            state.putIfAbsent("user.message", message);
        }
    }

    private void applyConfiguredRoute(Map<String, Object> state) {
        ExecutionProperties.ForceRoute forceRoute = properties.getWorkflow().getForceRoute();
        if (!forceRoute.isEnabled() || isBlank(forceRoute.getKey())) {
            return;
        }
        state.put(forceRoute.getKey(), forceRoute.getValue());
    }

    private void applyConfiguredDefaultOutput(Map<String, Object> state) {
        String outputKey = properties.getWorkflow().getOutputKey();
        String defaultOutput = properties.getWorkflow().getDefaultOutput();
        if (isBlank(outputKey) || isBlank(defaultOutput)) {
            return;
        }
        state.putIfAbsent(outputKey, defaultOutput);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
