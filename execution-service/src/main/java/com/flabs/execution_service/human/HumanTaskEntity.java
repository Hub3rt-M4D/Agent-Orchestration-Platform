package com.flabs.execution_service.human;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "human_tasks")
public class HumanTaskEntity {

    @Id
    private UUID id;

    private UUID workflowId;
    private UUID nodeId;
    private String userId;
    private String sessionId;
    private String outputKey;

    @Column(columnDefinition = "text")
    private String prompt;

    private String answerType;

    @Column(columnDefinition = "text")
    private String answerOptionsJson;

    @Column(columnDefinition = "text")
    private String defaultAnswerJson;

    @Column(columnDefinition = "text")
    private String stateJson;

    @Column(columnDefinition = "text")
    private String responseJson;

    private String timeoutAction;

    @Enumerated(EnumType.STRING)
    private HumanTaskStatus status;

    private Instant createdAt;
    private Instant expiresAt;
    private Instant completedAt;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (status == null) {
            status = HumanTaskStatus.PENDING;
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getWorkflowId() {
        return workflowId;
    }

    public void setWorkflowId(UUID workflowId) {
        this.workflowId = workflowId;
    }

    public UUID getNodeId() {
        return nodeId;
    }

    public void setNodeId(UUID nodeId) {
        this.nodeId = nodeId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getOutputKey() {
        return outputKey;
    }

    public void setOutputKey(String outputKey) {
        this.outputKey = outputKey;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getAnswerType() {
        return answerType;
    }

    public void setAnswerType(String answerType) {
        this.answerType = answerType;
    }

    public String getAnswerOptionsJson() {
        return answerOptionsJson;
    }

    public void setAnswerOptionsJson(String answerOptionsJson) {
        this.answerOptionsJson = answerOptionsJson;
    }

    public String getDefaultAnswerJson() {
        return defaultAnswerJson;
    }

    public void setDefaultAnswerJson(String defaultAnswerJson) {
        this.defaultAnswerJson = defaultAnswerJson;
    }

    public String getStateJson() {
        return stateJson;
    }

    public void setStateJson(String stateJson) {
        this.stateJson = stateJson;
    }

    public String getResponseJson() {
        return responseJson;
    }

    public void setResponseJson(String responseJson) {
        this.responseJson = responseJson;
    }

    public String getTimeoutAction() {
        return timeoutAction;
    }

    public void setTimeoutAction(String timeoutAction) {
        this.timeoutAction = timeoutAction;
    }

    public HumanTaskStatus getStatus() {
        return status;
    }

    public void setStatus(HumanTaskStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
