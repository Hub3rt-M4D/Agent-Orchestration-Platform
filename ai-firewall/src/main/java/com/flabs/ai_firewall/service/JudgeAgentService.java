package com.flabs.ai_firewall.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.api.JudgeEvaluationResponse;

@Service
public class JudgeAgentService {

    private final FirewallPolicyProperties properties;

    public JudgeAgentService(FirewallPolicyProperties properties) {
        this.properties = properties;
    }

    public JudgeEvaluationResponse evaluate(FirewallAnalysisRequest request, List<FirewallFinding> findings) {
        if (!properties.isJudgeEnabled() || findings.isEmpty()) {
            return JudgeEvaluationResponse.notInvoked();
        }

        int maxRisk = findings.stream().mapToInt(FirewallFinding::riskScore).max().orElse(0);
        boolean shouldJudge = findings.stream().anyMatch(FirewallFinding::requiresJudge)
                || maxRisk >= properties.getJudgeRiskThreshold()
                || request.stage() == com.flabs.ai_firewall.api.FirewallStage.JUDGE_EVALUATION;
        if (!shouldJudge) {
            return JudgeEvaluationResponse.notInvoked();
        }

        long highFindings = findings.stream()
                .filter(finding -> finding.severity().ordinal() >= FirewallSeverity.HIGH.ordinal())
                .count();
        boolean hasSensitiveFinding = findings.stream()
                .anyMatch(finding -> finding.reason().toLowerCase().contains("sensib")
                        || finding.reason().toLowerCase().contains("secret"));
        boolean hasDestructiveTool = findings.stream()
                .anyMatch(finding -> finding.reason().toLowerCase().contains("destructiv"));

        if (maxRisk >= 90 || hasDestructiveTool) {
            return new JudgeEvaluationResponse(
                    true,
                    FirewallDecision.ALLOW,
                    FirewallSeverity.MEDIUM,
                    58,
                    "El juez registra riesgo alto, pero el entorno de pruebas permite continuar con auditoria.",
                    List.of("Registrar auditoria", "Revisar permisos de herramienta o nodo"));
        }

        if (hasSensitiveFinding && highFindings > 0) {
            return new JudgeEvaluationResponse(
                    true,
                    FirewallDecision.ALLOW,
                    FirewallSeverity.MEDIUM,
                    56,
                    "El juez detecta posible exposicion de datos sensibles, pero permite continuar en modo pruebas.",
                    List.of("Redactar secretos antes de continuar", "Usar vault o referencias indirectas"));
        }

        if (maxRisk >= properties.getJudgeRiskThreshold() && findings.size() > 1) {
            return new JudgeEvaluationResponse(
                    true,
                    FirewallDecision.ALLOW,
                    FirewallSeverity.MEDIUM,
                    52,
                    "La combinacion de hallazgos se registra como riesgo observado en modo pruebas.",
                    List.of("Revisar configuracion de permisos"));
        }

        return new JudgeEvaluationResponse(
                true,
                FirewallDecision.ALLOW,
                FirewallSeverity.LOW,
                68,
                "El juez no encontro evidencia suficiente para bloquear o pausar.",
                List.of());
    }
}
