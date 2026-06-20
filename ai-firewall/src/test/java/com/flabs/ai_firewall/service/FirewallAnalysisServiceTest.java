package com.flabs.ai_firewall.service;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.api.FirewallStage;

import static org.assertj.core.api.Assertions.assertThat;

class FirewallAnalysisServiceTest {

    @Test
    void analyze_humanRequiredFindingIsNotAWorkflowDecision() {
        FirewallRule legacyRule = request -> List.of(new FirewallFinding(
                "LEGACY_HUMAN_REQUIRED",
                FirewallDecision.HUMAN_REQUIRED,
                FirewallSeverity.HIGH,
                82,
                "Hallazgo legado que antes pausaba el workflow.",
                true,
                List.of("Revisar permisos")));
        FirewallPolicyProperties properties = new FirewallPolicyProperties();
        properties.setJudgeEnabled(true);

        FirewallAnalysisService service = new FirewallAnalysisService(
                new DeterministicPolicyEngine(List.of(legacyRule)),
                new JudgeAgentService(properties));

        var response = service.analyze(request());

        assertThat(response.decision()).isEqualTo(FirewallDecision.ALLOW);
        assertThat(response.matchedRules()).containsExactly("LEGACY_HUMAN_REQUIRED");
    }

    @Test
    void analyze_blockFindingStillBlocks() {
        FirewallRule blockRule = request -> List.of(new FirewallFinding(
                "CRITICAL_BLOCK",
                FirewallDecision.BLOCK,
                FirewallSeverity.CRITICAL,
                96,
                "Riesgo critico.",
                false,
                List.of("Eliminar patron critico")));

        FirewallAnalysisService service = new FirewallAnalysisService(
                new DeterministicPolicyEngine(List.of(blockRule)),
                new JudgeAgentService(new FirewallPolicyProperties()));

        var response = service.analyze(request());

        assertThat(response.decision()).isEqualTo(FirewallDecision.BLOCK);
    }

    private FirewallAnalysisRequest request() {
        return new FirewallAnalysisRequest(
                FirewallStage.NODE_BEFORE_RUN,
                "user",
                "session",
                Map.of(),
                Map.of(),
                List.of(),
                Map.of(),
                Map.of("type", "NODE_BEFORE_RUN"),
                null);
    }
}
