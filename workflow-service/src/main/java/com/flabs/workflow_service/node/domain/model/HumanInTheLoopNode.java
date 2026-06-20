package com.flabs.workflow_service.node.domain.model;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.AnswerType;
import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class HumanInTheLoopNode extends Node {

    @NotBlank @Size(min = 1, max = 5000)
    private final String userPrompt;
    @NotNull
    private final AnswerType answerType;
    private final Map<String, Object> answerOptions;
    @DecimalMin(value = "0.0", inclusive = true)
    private final float timeoutSec;
    @NotBlank @Size(min = 1, max = 50)
    private final String timeoutAction;
    private final Map<String, Object> defaultAnswer;
    @Size(max = 100)
    private final String assignedRole;
    private final UUID assignedUserId;
    private final boolean saveResponse;

    public HumanInTheLoopNode(
            NodeFields fields,
            String userPrompt,
            AnswerType answerType,
            Map<String, Object> answerOptions,
            float timeoutSec,
            String timeoutAction,
            Map<String, Object> defaultAnswer,
            String assignedRole,
            UUID assignedUserId,
            boolean saveResponse) {
        super(NodeType.HUMAN_IN_THE_LOOP_NODE, fields);

        this.userPrompt = userPrompt;
        this.answerType = answerType;
        this.answerOptions = answerOptions;
        this.timeoutSec = timeoutSec;
        this.timeoutAction = timeoutAction;
        this.defaultAnswer = defaultAnswer;
        this.assignedRole = assignedRole;
        this.assignedUserId = assignedUserId;
        this.saveResponse = saveResponse;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public AnswerType getAnswerType() {
        return answerType;
    }

    public Map<String, Object> getAnswerOptions() {
        return answerOptions;
    }

    public float getTimeoutSec() {
        return timeoutSec;
    }

    public String getTimeoutAction() {
        return timeoutAction;
    }

    public Map<String, Object> getDefaultAnswer() {
        return defaultAnswer;
    }

    public String getAssignedRole() {
        return assignedRole;
    }

    public UUID getAssignedUserId() {
        return assignedUserId;
    }

    public boolean isSaveResponse() {
        return saveResponse;
    }
}
