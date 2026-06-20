package com.flabs.ai_firewall.service;

import java.util.List;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;
import com.flabs.ai_firewall.api.FirewallFinding;

public interface FirewallRule {

    List<FirewallFinding> evaluate(FirewallAnalysisRequest request);
}
