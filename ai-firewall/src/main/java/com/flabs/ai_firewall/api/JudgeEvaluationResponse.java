package com.flabs.ai_firewall.api;

import java.util.List;

public record JudgeEvaluationResponse(
        boolean invoked,
        FirewallDecision decision,
        FirewallSeverity severity,
        int confidence,
        String reason,
        List<String> recommendedControls) {

    public JudgeEvaluationResponse {
        decision = decision == null ? FirewallDecision.ALLOW : decision;
        severity = severity == null ? FirewallSeverity.LOW : severity;
        confidence = Math.max(0, Math.min(100, confidence));
        reason = reason == null ? "" : reason;
        recommendedControls = recommendedControls == null ? List.of() : List.copyOf(recommendedControls);
    }

    public static JudgeEvaluationResponse notInvoked() {
        return new JudgeEvaluationResponse(false, FirewallDecision.ALLOW, FirewallSeverity.LOW, 0, "", List.of());
    }
}
