package com.flabs.ai_firewall.service.rules;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallStage;
import com.flabs.ai_firewall.service.FirewallPolicyProperties;

import static org.assertj.core.api.Assertions.assertThat;

class ModelPolicyRuleTest {

    private final ModelPolicyRule rule = new ModelPolicyRule(new FirewallPolicyProperties());

    @Test
    void evaluate_uuidModelReference_skipsPolicyFinding() {
        var request = nodeSaveRequest("TOOL_NODE", Map.of(
                "model", "00000000-0000-0000-0000-000000000001"));

        var findings = rule.evaluate(request);

        assertThat(findings).isEmpty();
    }

    @Test
    void evaluate_allowedModel_allowsWithoutFinding() {
        var request = nodeSaveRequest("TOOL_NODE", Map.of(
                "model", "gemini-2.5-flash"));

        var findings = rule.evaluate(request);

        assertThat(findings).isEmpty();
    }

    @Test
    void evaluate_unknownModel_reportsFinding() {
        var request = nodeSaveRequest("TOOL_NODE", Map.of(
                "model", "unknown-model"));

        var findings = rule.evaluate(request);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).decision()).isEqualTo(FirewallDecision.ALLOW);
        assertThat(findings.get(0).requiresJudge()).isFalse();
        assertThat(findings.get(0).riskScore()).isLessThan(50);
        assertThat(findings.get(0).ruleId()).isEqualTo("MODEL_NOT_ALLOWED");
    }

    private FirewallAnalysisRequest nodeSaveRequest(String type, Map<String, Object> spec) {
        return new FirewallAnalysisRequest(
                FirewallStage.NODE_SAVE,
                null,
                null,
                Map.of(),
                Map.of("type", type, "spec", spec),
                List.of(),
                Map.of(),
                Map.of("type", "NODE_SAVE"),
                null);
    }
}
