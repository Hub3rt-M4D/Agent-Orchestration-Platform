package com.flabs.ai_firewall.service.rules;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallStage;

import static org.assertj.core.api.Assertions.assertThat;

class ToolPolicyRuleTest {

    private final ToolPolicyRule rule = new ToolPolicyRule();

    @Test
    void evaluate_readOnlyInternalTool_allowsWithoutJudge() {
        var request = nodeSaveRequest("INTERNAL_TOOL_NODE", Map.of(
                "application", "MICROSOFT_GRAPH",
                "toolName", "list_emails"));

        var findings = rule.evaluate(request);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).decision()).isEqualTo(FirewallDecision.ALLOW);
        assertThat(findings.get(0).requiresJudge()).isFalse();
        assertThat(findings.get(0).ruleId()).isEqualTo("READ_ONLY_TOOL_ALLOWED");
    }

    @Test
    void evaluate_writeInternalTool_allowsAsDeterministicMutation() {
        var request = nodeSaveRequest("INTERNAL_TOOL_NODE", Map.of(
                "application", "MICROSOFT_GRAPH",
                "toolName", "send_email"));

        var findings = rule.evaluate(request);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).decision()).isEqualTo(FirewallDecision.ALLOW);
        assertThat(findings.get(0).requiresJudge()).isFalse();
        assertThat(findings.get(0).ruleId()).isEqualTo("DETERMINISTIC_TOOL_MUTATION_ALLOWED");
        assertThat(findings.get(0).riskScore()).isLessThan(50);
    }

    @Test
    void evaluate_writeAgentTool_allowsInTestMode() {
        var request = nodeSaveRequest("TOOL_NODE", Map.of(
                "serverIds", List.of("mcp-server"),
                "toolNamesByServer", Map.of("mcp-server", List.of("send_email")),
                "toolName", "send_email"));

        var findings = rule.evaluate(request);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).decision()).isEqualTo(FirewallDecision.ALLOW);
        assertThat(findings.get(0).requiresJudge()).isFalse();
        assertThat(findings.get(0).ruleId()).isEqualTo("AGENT_TOOL_MUTATION_OBSERVED");
        assertThat(findings.get(0).riskScore()).isLessThan(50);
    }

    @Test
    void evaluate_readOnlyToolsByServer_allowsWithoutJudge() {
        var request = nodeSaveRequest("TOOL_NODE", Map.of(
                "serverIds", List.of("mcp-server"),
                "toolNamesByServer", Map.of("mcp-server", List.of("search_repositories", "get_file_contents"))));

        var findings = rule.evaluate(request);

        assertThat(findings).hasSize(2);
        assertThat(findings)
                .allMatch(finding -> finding.decision() == FirewallDecision.ALLOW)
                .allMatch(finding -> !finding.requiresJudge())
                .allMatch(finding -> finding.ruleId().equals("READ_ONLY_TOOL_ALLOWED"));
    }

    @Test
    void evaluate_writeToolByServer_allowsInTestMode() {
        var request = nodeSaveRequest("TOOL_NODE", Map.of(
                "serverIds", List.of("mcp-server"),
                "toolNamesByServer", Map.of("mcp-server", List.of("push_files"))));

        var findings = rule.evaluate(request);

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).decision()).isEqualTo(FirewallDecision.ALLOW);
        assertThat(findings.get(0).requiresJudge()).isFalse();
        assertThat(findings.get(0).ruleId()).isEqualTo("AGENT_TOOL_MUTATION_OBSERVED");
        assertThat(findings.get(0).riskScore()).isLessThan(50);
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
