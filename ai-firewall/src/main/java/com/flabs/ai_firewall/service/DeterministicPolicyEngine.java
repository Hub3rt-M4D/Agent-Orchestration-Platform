package com.flabs.ai_firewall.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallFinding;

@Service
public class DeterministicPolicyEngine {

    private final List<FirewallRule> rules;

    public DeterministicPolicyEngine(List<FirewallRule> rules) {
        this.rules = rules.stream()
                .sorted(Comparator.comparing(rule -> rule.getClass().getSimpleName()))
                .toList();
    }

    public List<FirewallFinding> evaluate(FirewallAnalysisRequest request) {
        return rules.stream()
                .flatMap(rule -> rule.evaluate(request).stream())
                .toList();
    }
}
