package com.flabs.execution_service.history;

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
@Table(name = "workflow_executions")
public class WorkflowExecutionEntity {

    @Id
    private UUID id;

    private UUID workflowId;
    private String workflowName;
    private Integer workflowVersion;
    private UUID compiledWorkflowId;
    private String sourceHash;
    private String userId;
    private String sessionId;

    @Enumerated(EnumType.STRING)
    private WorkflowExecutionStatus status;

    private Instant startedAt;
    private Instant endedAt;
    private Long durationMs;

    @Column(columnDefinition = "text")
    private String finalOutput;

    @Column(columnDefinition = "text")
    private String errorMessage;

    @Column(columnDefinition = "text")
    private String requestJson;

    @Column(columnDefinition = "text")
    private String resultJson;

    @Column(columnDefinition = "text")
    private String compiledWorkflowJson;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (status == null) {
            status = WorkflowExecutionStatus.RUNNING;
        }
        if (startedAt == null) {
            startedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getWorkflowId() { return workflowId; }
    public void setWorkflowId(UUID workflowId) { this.workflowId = workflowId; }

    public String getWorkflowName() { return workflowName; }
    public void setWorkflowName(String workflowName) { this.workflowName = workflowName; }

    public Integer getWorkflowVersion() { return workflowVersion; }
    public void setWorkflowVersion(Integer workflowVersion) { this.workflowVersion = workflowVersion; }

    public UUID getCompiledWorkflowId() { return compiledWorkflowId; }
    public void setCompiledWorkflowId(UUID compiledWorkflowId) { this.compiledWorkflowId = compiledWorkflowId; }

    public String getSourceHash() { return sourceHash; }
    public void setSourceHash(String sourceHash) { this.sourceHash = sourceHash; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public WorkflowExecutionStatus getStatus() { return status; }
    public void setStatus(WorkflowExecutionStatus status) { this.status = status; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public String getFinalOutput() { return finalOutput; }
    public void setFinalOutput(String finalOutput) { this.finalOutput = finalOutput; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getRequestJson() { return requestJson; }
    public void setRequestJson(String requestJson) { this.requestJson = requestJson; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public String getCompiledWorkflowJson() { return compiledWorkflowJson; }
    public void setCompiledWorkflowJson(String compiledWorkflowJson) { this.compiledWorkflowJson = compiledWorkflowJson; }
}
