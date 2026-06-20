package com.flabs.execution_service.model;

import java.util.HashMap;
import java.util.Map;

public class WorkflowExecutionRequest {

    private String userMessage;
    private String userId;
    private String sessionId;
    private String workflowName;
    private Map<String, Object> initialState = new HashMap<>();

    public WorkflowExecutionRequest() {}

    public String getUserMessage() { return userMessage; }
    public void setUserMessage(String userMessage) { this.userMessage = userMessage; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getWorkflowName() { return workflowName; }
    public void setWorkflowName(String workflowName) { this.workflowName = workflowName; }

    public Map<String, Object> getInitialState() { return initialState; }
    public void setInitialState(Map<String, Object> initialState) {
        this.initialState = initialState == null ? new HashMap<>() : initialState;
    }
}
