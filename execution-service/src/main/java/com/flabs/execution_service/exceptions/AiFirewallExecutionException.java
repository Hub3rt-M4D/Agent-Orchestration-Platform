package com.flabs.execution_service.exceptions;

import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;

public class AiFirewallExecutionException extends AgentExecutionException {

    private final SecurityEvent securityEvent;

    public AiFirewallExecutionException(String message) {
        this(message, null, null);
    }

    public AiFirewallExecutionException(String message, Throwable cause) {
        this(message, cause, null);
    }

    public AiFirewallExecutionException(String message, SecurityEvent securityEvent) {
        this(message, null, securityEvent);
    }

    public AiFirewallExecutionException(String message, Throwable cause, SecurityEvent securityEvent) {
        super(message, cause);
        this.securityEvent = securityEvent;
    }

    public SecurityEvent getSecurityEvent() {
        return securityEvent;
    }
}
