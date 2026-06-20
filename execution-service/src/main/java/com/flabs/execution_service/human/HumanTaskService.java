package com.flabs.execution_service.human;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.runtime.executor.HumanInputExecutor;

@Service
public class HumanTaskService implements HumanInputExecutor {

    private final HumanTaskRepository repository;
    private final ObjectMapper objectMapper;

    public HumanTaskService(HumanTaskRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public HumanInputResult requestInput(HumanInputRequest request) {
        String userId = normalizeUserId(request.userId());
        String sessionId = normalizeSessionId(request.sessionId());
        HumanTaskEntity task = repository
                .findFirstByWorkflowIdAndNodeIdAndSessionIdAndUserIdAndStatusOrderByCreatedAtDesc(
                        request.workflowId(),
                        request.nodeId(),
                        sessionId,
                        userId,
                        HumanTaskStatus.PENDING)
                .orElseGet(() -> repository.save(newTask(request, userId, sessionId)));

        return new HumanInputResult(
                false,
                null,
                "WAITING_FOR_HUMAN",
                0,
                Map.of(
                        "status", "WAITING_FOR_HUMAN",
                        "taskId", task.getId().toString()));
    }

    @Transactional(readOnly = true)
    public List<HumanTaskResponse> listForUser(String userId, HumanTaskStatus status) {
        List<HumanTaskEntity> tasks = status == null
                ? repository.findByUserIdOrderByCreatedAtDesc(userId)
                : repository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status);
        return tasks.stream().map(this::toResponse).toList();
    }

    @Transactional
    public HumanTaskEntity complete(UUID taskId, String userId, Object answer) {
        HumanTaskEntity task = repository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Human task not found: " + taskId));
        if (userId != null && !userId.isBlank() && !userId.equals(task.getUserId())) {
            throw new IllegalArgumentException("Human task does not belong to user " + userId);
        }
        if (task.getStatus() != HumanTaskStatus.PENDING) {
            return task;
        }
        task.setResponseJson(writeJson(answer));
        task.setStatus(HumanTaskStatus.COMPLETED);
        task.setCompletedAt(Instant.now());
        return repository.save(task);
    }

    public Map<String, Object> resumeState(HumanTaskEntity task) {
        Map<String, Object> state = new LinkedHashMap<>(readMap(task.getStateJson()));
        state.remove("__workflow.status");
        state.remove("__human_task_id");
        state.remove("__human_task_node_id");
        state.remove("__workflow.resume_from_node_id");
        state.remove("workflow.output");
        if (task.getNodeId() != null) {
            state.put("__workflow.resume_from_node_id", task.getNodeId().toString());
        }
        if (task.getOutputKey() != null && !task.getOutputKey().isBlank()) {
            state.put(task.getOutputKey(), readObject(task.getResponseJson()));
        }
        return state;
    }

    public HumanTaskResponse toResponse(HumanTaskEntity task) {
        return new HumanTaskResponse(
                task.getId(),
                task.getWorkflowId(),
                task.getNodeId(),
                task.getUserId(),
                task.getSessionId(),
                task.getOutputKey(),
                task.getPrompt(),
                task.getAnswerType(),
                readMap(task.getAnswerOptionsJson()),
                readMap(task.getDefaultAnswerJson()),
                readObject(task.getResponseJson()),
                task.getTimeoutAction(),
                task.getStatus(),
                task.getCreatedAt(),
                task.getExpiresAt(),
                task.getCompletedAt());
    }

    private HumanTaskEntity newTask(HumanInputRequest request, String userId, String sessionId) {
        Instant now = Instant.now();
        HumanTaskEntity task = new HumanTaskEntity();
        task.setId(UUID.randomUUID());
        task.setWorkflowId(request.workflowId());
        task.setNodeId(request.nodeId());
        task.setUserId(userId);
        task.setSessionId(sessionId);
        task.setOutputKey(request.outputKey());
        task.setPrompt(request.prompt() == null ? "" : request.prompt());
        task.setAnswerType(request.answerType());
        task.setAnswerOptionsJson(writeJson(request.answerOptions()));
        task.setDefaultAnswerJson(writeJson(request.defaultAnswer()));
        task.setStateJson(writeJson(request.state()));
        task.setTimeoutAction(request.timeoutAction());
        task.setStatus(HumanTaskStatus.PENDING);
        task.setCreatedAt(now);
        if (request.timeout() != null && !request.timeout().isZero() && !request.timeout().isNegative()) {
            task.setExpiresAt(now.plus(request.timeout()));
        }
        return task;
    }

    private String normalizeUserId(String userId) {
        return userId == null || userId.isBlank() ? "anonymous-user" : userId;
    }

    private String normalizeSessionId(String sessionId) {
        return sessionId == null || sessionId.isBlank() ? UUID.randomUUID().toString() : sessionId;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Map.of() : value);
        } catch (Exception e) {
            throw new IllegalArgumentException("Could not serialize human task data", e);
        }
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of();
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
