package com.flabs.ai_firewall.service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallAnalysisResponse;
import com.flabs.ai_firewall.api.FirewallDecision;
import com.flabs.ai_firewall.api.FirewallFinding;
import com.flabs.ai_firewall.api.FirewallSeverity;
import com.flabs.ai_firewall.api.JudgeEvaluationResponse;

@Service
public class FirewallAnalysisService {

    private final DeterministicPolicyEngine deterministicPolicyEngine;
    private final JudgeAgentService judgeAgentService;

    public FirewallAnalysisService(
            DeterministicPolicyEngine deterministicPolicyEngine,
            JudgeAgentService judgeAgentService) {
        this.deterministicPolicyEngine = deterministicPolicyEngine;
        this.judgeAgentService = judgeAgentService;
    }

    public FirewallAnalysisResponse analyze(FirewallAnalysisRequest request) {
        List<FirewallFinding> findings = deterministicPolicyEngine.evaluate(request);
        JudgeEvaluationResponse judge = judgeAgentService.evaluate(request, findings);
        FirewallDecision decision = finalDecision(findings, judge);
        FirewallSeverity severity = finalSeverity(findings, judge);
        int riskScore = Math.max(
                findings.stream().mapToInt(FirewallFinding::riskScore).max().orElse(0),
                judge.invoked() ? judge.confidence() : 0);

        List<String> reasons = Stream.concat(
                        findings.stream().map(FirewallFinding::reason),
                        judge.invoked() && !judge.reason().isBlank() ? Stream.of(judge.reason()) : Stream.empty())
                .filter(reason -> reason != null && !reason.isBlank())
                .distinct()
                .toList();

        List<String> suggestedActions = Stream.concat(
                        findings.stream().flatMap(finding -> finding.suggestedActions().stream()),
                        judge.recommendedControls().stream())
                .filter(action -> action != null && !action.isBlank())
                .distinct()
                .toList();

        return new FirewallAnalysisResponse(
                UUID.randomUUID().toString(),
                request.stage(),
                decision,
                severity,
                riskScore,
                reasons,
                findings.stream().map(FirewallFinding::ruleId).distinct().toList(),
                findings,
                judge,
                suggestedActions);
    }

    private FirewallDecision finalDecision(List<FirewallFinding> findings, JudgeEvaluationResponse judge) {
        if (findings.stream().anyMatch(finding -> finding.decision() == FirewallDecision.BLOCK)) {
            return FirewallDecision.BLOCK;
        }
        if (judge.invoked() && judge.decision() == FirewallDecision.BLOCK) {
            return FirewallDecision.BLOCK;
        }
        return FirewallDecision.ALLOW;
    }

    private FirewallSeverity finalSeverity(List<FirewallFinding> findings, JudgeEvaluationResponse judge) {
        return Stream.concat(
                        findings.stream().map(FirewallFinding::severity),
                        judge.invoked() ? Stream.of(judge.severity()) : Stream.empty())
                .max(Comparator.comparing(Enum::ordinal))
                .orElse(FirewallSeverity.LOW);
    }
}
