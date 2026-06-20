package com.flabs.ai_firewall.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "firewall.policy")
public class FirewallPolicyProperties {

    private boolean judgeEnabled = false;
    private int judgeRiskThreshold = 80;
    private List<String> allowedModels = new ArrayList<>(List.of(
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gpt-4o-mini",
            "gpt-4.1-mini"));

    public boolean isJudgeEnabled() {
        return judgeEnabled;
    }

    public void setJudgeEnabled(boolean judgeEnabled) {
        this.judgeEnabled = judgeEnabled;
    }

    public int getJudgeRiskThreshold() {
        return judgeRiskThreshold;
    }

    public void setJudgeRiskThreshold(int judgeRiskThreshold) {
        this.judgeRiskThreshold = judgeRiskThreshold;
    }

    public List<String> getAllowedModels() {
        return allowedModels;
    }

    public void setAllowedModels(List<String> allowedModels) {
        this.allowedModels = allowedModels == null ? List.of() : List.copyOf(allowedModels);
    }
}
