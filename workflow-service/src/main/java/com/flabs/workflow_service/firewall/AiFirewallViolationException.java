package com.flabs.workflow_service.firewall;

import com.flabs.workflow_service.shared.exceptions.BusinessRuleException;

public class AiFirewallViolationException extends BusinessRuleException {

    public AiFirewallViolationException(String message) {
        super(message, "AI_FIREWALL_BLOCKED");
    }
}
