package com.flabs.ai_firewall.api;

public enum FirewallStage {
    WORKFLOW_SAVE,
    NODE_SAVE,
    EXECUTION_START,
    NODE_BEFORE_RUN,
    TOOL_BEFORE_CALL,
    OUTPUT_AFTER_RUN,
    JUDGE_EVALUATION
}
