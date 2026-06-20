package com.flabs.execution_service.runner;

import com.flabs.execution_service.mapper.LlmAgentMapper;

public class AgentRunRequest {

    private final LlmAgentMapper agentConfig;
    private final String userMessage;
    private final String userId;
    private final String sessionId;

    private AgentRunRequest(Builder builder) {
        this.agentConfig = builder.agentConfig;
        this.userMessage = builder.userMessage;
        this.userId = builder.userId;
        this.sessionId = builder.sessionId;
    }

    public LlmAgentMapper getAgentConfig() {
        return agentConfig;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public String getUserId() {
        return userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private LlmAgentMapper agentConfig;
        private String userMessage;
        private String userId;
        private String sessionId;

        public Builder agentConfig(LlmAgentMapper agentConfig) {
            this.agentConfig = agentConfig;
            return this;
        }

        public Builder userMessage(String userMessage) {
            this.userMessage = userMessage;
            return this;
        }

        public Builder userId(String userId) {
            this.userId = userId;
            return this;
        }

        public Builder sessionId(String sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        public AgentRunRequest build() {
            if (agentConfig == null)
                throw new IllegalStateException("agentConfig is required");
            if (userMessage == null || userMessage.isBlank())
                throw new IllegalStateException("userMessage is required");
            if (userId == null || userId.isBlank())
                throw new IllegalStateException("userId is required");
            if (sessionId == null || sessionId.isBlank())
                throw new IllegalStateException("sessionId is required");
            return new AgentRunRequest(this);
        }
    }
}
