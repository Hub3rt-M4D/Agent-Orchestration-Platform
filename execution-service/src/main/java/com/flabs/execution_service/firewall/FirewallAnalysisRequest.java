package com.flabs.execution_service.firewall;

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
}
