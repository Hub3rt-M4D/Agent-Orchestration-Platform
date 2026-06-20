package com.flabs.ai_firewall.api;

import java.util.List;

public record FirewallFinding(
        String ruleId,
        FirewallDecision decision,
        FirewallSeverity severity,
        int riskScore,
        String reason,
        boolean requiresJudge,
        List<String> suggestedActions) {

    public FirewallFinding {
        decision = decision == null ? FirewallDecision.ALLOW : decision;
        severity = severity == null ? FirewallSeverity.LOW : severity;
        riskScore = Math.max(0, Math.min(100, riskScore));
        reason = reason == null ? "" : reason;
        suggestedActions = suggestedActions == null ? List.of() : List.copyOf(suggestedActions);
    }
}
