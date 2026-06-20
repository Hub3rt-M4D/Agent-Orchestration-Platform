package com.flabs.ai_firewall.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record FirewallAnalysisRequest(
        FirewallStage stage,
        String userId,
        String departmentId,
        Map<String, Object> workflow,
        Map<String, Object> node,
        List<Map<String, Object>> nodes,
        Map<String, Object> inputs,
        Map<String, Object> requestedAction,
        Object output) {

    public FirewallAnalysisRequest {
        workflow = immutableMap(workflow);
        node = immutableMap(node);
        nodes = immutableList(nodes);
        inputs = immutableMap(inputs);
        requestedAction = immutableMap(requestedAction);
    }

    public FirewallAnalysisRequest withStage(FirewallStage newStage) {
        return new FirewallAnalysisRequest(
                newStage,
                userId,
                departmentId,
                workflow,
                node,
                nodes,
                inputs,
                requestedAction,
                output);
    }

    private static Map<String, Object> immutableMap(Map<String, Object> value) {
        if (value == null || value.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(value));
    }

    private static List<Map<String, Object>> immutableList(List<Map<String, Object>> value) {
        if (value == null || value.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> copy = new ArrayList<>();
        for (Map<String, Object> item : value) {
            copy.add(immutableMap(item));
        }
        return Collections.unmodifiableList(copy);
    }
}
