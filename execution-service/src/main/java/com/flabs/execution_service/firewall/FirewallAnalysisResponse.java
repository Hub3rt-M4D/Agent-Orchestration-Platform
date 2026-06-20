package com.flabs.execution_service.firewall;

import java.util.List;
import java.util.Map;

public record FirewallAnalysisResponse(
        String caseId,
        FirewallStage stage,
        FirewallDecision decision,
        String severity,
        int riskScore,
        List<String> reasons,
        List<String> matchedRules,
        List<Map<String, Object>> findings,
        Map<String, Object> judge,
        List<String> suggestedActions) {
}
