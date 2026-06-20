package com.flabs.ai_firewall.api;

import java.util.List;

public record FirewallAnalysisResponse(
        String caseId,
        FirewallStage stage,
        FirewallDecision decision,
        FirewallSeverity severity,
        int riskScore,
        List<String> reasons,
        List<String> matchedRules,
        List<FirewallFinding> findings,
        JudgeEvaluationResponse judge,
        List<String> suggestedActions) {

    public FirewallAnalysisResponse {
        decision = decision == null ? FirewallDecision.ALLOW : decision;
        severity = severity == null ? FirewallSeverity.LOW : severity;
        riskScore = Math.max(0, Math.min(100, riskScore));
        reasons = reasons == null ? List.of() : List.copyOf(reasons);
        matchedRules = matchedRules == null ? List.of() : List.copyOf(matchedRules);
        findings = findings == null ? List.of() : List.copyOf(findings);
        judge = judge == null ? JudgeEvaluationResponse.notInvoked() : judge;
        suggestedActions = suggestedActions == null ? List.of() : List.copyOf(suggestedActions);
    }
}
