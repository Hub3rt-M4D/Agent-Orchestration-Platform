package com.flabs.execution_service.history;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.WorkflowExecutionResult;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionEnvelope;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionStep;
import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.service.ExecutionRequestContext;

@Service
public class WorkflowExecutionHistoryService {

    private static final int DEFAULT_LIMIT = 100;
    private static final int MAX_LIMIT = 500;

    private final WorkflowExecutionRepository repository;
    private final ObjectMapper objectMapper;

    public WorkflowExecutionHistoryService(
            WorkflowExecutionRepository repository,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public WorkflowExecutionEntity start(
            UUID workflowId,
            ExecutionRequestContext context,
            CompiledWorkflow compiledWorkflow) {
        WorkflowExecutionEntity entity = resumeCandidate(workflowId, context)
                .orElseGet(WorkflowExecutionEntity::new);

        entity.setWorkflowId(workflowId);
        String workflowName = blankToNull(context.workflowName());
        if (workflowName != null || entity.getWorkflowName() == null) {
            entity.setWorkflowName(workflowName);
        }
        entity.setWorkflowVersion(compiledWorkflow.workflowVersion());
        entity.setCompiledWorkflowId(compiledWorkflow.compiledWorkflowId());
        entity.setSourceHash(compiledWorkflow.sourceHash());
        entity.setUserId(context.userId());
        entity.setSessionId(context.sessionId());
        entity.setStatus(WorkflowExecutionStatus.RUNNING);
        if (entity.getStartedAt() == null) {
            entity.setStartedAt(Instant.now());
        }
        entity.setEndedAt(null);
        entity.setErrorMessage(null);
        entity.setRequestJson(writeJson(requestSnapshot(context)));
        entity.setCompiledWorkflowJson(writeJson(compiledWorkflow));
        return repository.save(entity);
    }

    @Transactional
    public WorkflowExecutionResult finishSuccess(
            WorkflowExecutionEntity entity,
            WorkflowExecutionResult currentResult,
            long durationMs) {
        WorkflowExecutionResult result = mergeWithPrevious(entity, currentResult);
        result.setExecutionId(entity.getId());

        WorkflowExecutionStatus status = waitingForHuman(result)
                ? WorkflowExecutionStatus.WAITING_HUMAN
                : WorkflowExecutionStatus.COMPLETED;
        entity.setStatus(status);
        entity.setDurationMs(durationMs);
        entity.setFinalOutput(result.getFinalOutput());
        entity.setResultJson(writeJson(result));
        if (status == WorkflowExecutionStatus.COMPLETED) {
            entity.setEndedAt(Instant.now());
        }
        repository.save(entity);
        return result;
    }

    @Transactional
    public void finishFailure(WorkflowExecutionEntity entity, Throwable error, long durationMs) {
        finishFailure(entity, error, durationMs, List.of(), List.of(), List.of());
    }

    @Transactional
    public void finishFailure(
            WorkflowExecutionEntity entity,
            Throwable error,
            long durationMs,
            List<NodeExecutionStep> steps,
            List<NodeExecutionEnvelope> envelopes,
            List<SecurityEvent> securityEvents) {
        WorkflowExecutionResult result = new WorkflowExecutionResult(
                entity.getWorkflowId(),
                steps,
                envelopes,
                error.getMessage(),
                securityEvents);
        result = mergeWithPrevious(entity, result);
        result.setExecutionId(entity.getId());

        entity.setStatus(WorkflowExecutionStatus.FAILED);
        entity.setEndedAt(Instant.now());
        entity.setDurationMs(durationMs);
        entity.setErrorMessage(error.getMessage());
        entity.setFinalOutput(result.getFinalOutput());
        entity.setResultJson(writeJson(result));
        repository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<WorkflowExecutionSummary> list(UUID workflowId, String userId, int limit) {
        PageRequest pageable = PageRequest.of(0, normalizedLimit(limit));
        List<WorkflowExecutionEntity> entities;
        if (workflowId != null && userId != null && !userId.isBlank()) {
            entities = repository.findByWorkflowIdAndUserIdOrderByStartedAtDesc(workflowId, userId, pageable);
        } else if (workflowId != null) {
            entities = repository.findByWorkflowIdOrderByStartedAtDesc(workflowId, pageable);
        } else if (userId != null && !userId.isBlank()) {
            entities = repository.findByUserIdOrderByStartedAtDesc(userId, pageable);
        } else {
            entities = repository.findAllByOrderByStartedAtDesc(pageable);
        }
        return entities.stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public WorkflowExecutionDetail detail(UUID executionId) {
        WorkflowExecutionEntity entity = repository.findById(executionId)
                .orElseThrow(() -> new IllegalArgumentException("Execution not found: " + executionId));
        return toDetail(entity);
    }

    private java.util.Optional<WorkflowExecutionEntity> resumeCandidate(
            UUID workflowId,
            ExecutionRequestContext context) {
        if (!context.initialState().containsKey("__workflow.resume_from_node_id")) {
            return java.util.Optional.empty();
        }
        return repository.findFirstByWorkflowIdAndSessionIdAndUserIdAndStatusOrderByStartedAtDesc(
                workflowId,
                context.sessionId(),
                context.userId(),
                WorkflowExecutionStatus.WAITING_HUMAN);
    }

    private WorkflowExecutionResult mergeWithPrevious(
            WorkflowExecutionEntity entity,
            WorkflowExecutionResult currentResult) {
        WorkflowExecutionResult previous = readResult(entity.getResultJson());
        if (previous == null
                || previous.getSteps().isEmpty()
                && previous.getEnvelopes().isEmpty()
                && previous.getSecurityEvents().isEmpty()) {
            return currentResult;
        }

        boolean currentWaitingForHuman = waitingForHuman(currentResult);
        List<WorkflowExecutionResult.NodeExecutionStep> steps = currentWaitingForHuman
                ? new ArrayList<>(previous.getSteps())
                : previous.getSteps().stream()
                        .filter(step -> step.getOutput() == null
                                || !step.getOutput().contains("status=waiting_human"))
                        .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        steps.addAll(currentResult.getSteps());
        List<WorkflowExecutionResult.NodeExecutionEnvelope> envelopes = currentWaitingForHuman
                ? new ArrayList<>(previous.getEnvelopes())
                : previous.getEnvelopes().stream()
                        .filter(envelope -> !isHumanWaitingMarker(envelope))
                        .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        envelopes.addAll(currentResult.getEnvelopes());
        List<WorkflowExecutionResult.SecurityEvent> securityEvents = new ArrayList<>(previous.getSecurityEvents());
        securityEvents.addAll(currentResult.getSecurityEvents());
        return new WorkflowExecutionResult(
                currentResult.getWorkflowId(),
                steps,
                envelopes,
                currentResult.getFinalOutput(),
                securityEvents);
    }

    private boolean isHumanWaitingMarker(NodeExecutionEnvelope envelope) {
        if (envelope == null || envelope.getOutputKey() == null) {
            return false;
        }
        return switch (envelope.getOutputKey()) {
            case "__workflow.status", "__human_task_id", "__human_task_node_id" -> true;
            default -> false;
        };
    }

    private boolean waitingForHuman(WorkflowExecutionResult result) {
        if (result == null) {
            return false;
        }
        boolean statusEnvelope = result.getEnvelopes().stream()
                .anyMatch(envelope ->
                        "__workflow.status".equals(envelope.getOutputKey())
                                && "WAITING_FOR_HUMAN".equals(String.valueOf(envelope.getOutput())));
        return statusEnvelope
                || result.getSteps().stream()
                        .anyMatch(step -> step.getOutput() != null && step.getOutput().contains("status=waiting_human"))
                || (result.getFinalOutput() != null
                        && result.getFinalOutput().toLowerCase().contains("esperando respuesta humana"));
    }

    private WorkflowExecutionSummary toSummary(WorkflowExecutionEntity entity) {
        return new WorkflowExecutionSummary(
                entity.getId(),
                entity.getWorkflowId(),
                entity.getWorkflowName(),
                entity.getWorkflowVersion(),
                entity.getUserId(),
                entity.getSessionId(),
                entity.getStatus(),
                entity.getStartedAt(),
                entity.getEndedAt(),
                entity.getDurationMs(),
                preview(entity.getFinalOutput()),
                entity.getErrorMessage());
    }

    private WorkflowExecutionDetail toDetail(WorkflowExecutionEntity entity) {
        WorkflowExecutionResult result = readResult(entity.getResultJson());
        if (result == null) {
            result = new WorkflowExecutionResult(
                    entity.getWorkflowId(),
                    List.of(),
                    entity.getFinalOutput());
        }
        result.setExecutionId(entity.getId());

        return new WorkflowExecutionDetail(
                entity.getId(),
                entity.getWorkflowId(),
                entity.getWorkflowName(),
                entity.getWorkflowVersion(),
                entity.getCompiledWorkflowId(),
                entity.getSourceHash(),
                entity.getUserId(),
                entity.getSessionId(),
                entity.getStatus(),
                entity.getStartedAt(),
                entity.getEndedAt(),
                entity.getDurationMs(),
                entity.getErrorMessage(),
                result,
                readObject(entity.getCompiledWorkflowJson()));
    }

    private Map<String, Object> requestSnapshot(ExecutionRequestContext context) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("userMessage", context.userMessage());
        snapshot.put("userId", context.userId());
        snapshot.put("sessionId", context.sessionId());
        snapshot.put("workflowName", context.workflowName());
        snapshot.put("initialState", context.initialState());
        return snapshot;
    }

    private int normalizedLimit(int limit) {
        if (limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private String preview(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String normalized = value.replaceAll("\\s+", " ").trim();
        return normalized.length() > 240 ? normalized.substring(0, 240) + "..." : normalized;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Map.of() : value);
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not serialize workflow execution history", e);
        }
    }

    private WorkflowExecutionResult readResult(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, WorkflowExecutionResult.class);
        } catch (Exception e) {
            return null;
        }
    }

    private Object readObject(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return null;
        }
    }
}
