package com.flabs.workflow_service.node.persistence.entity.specialization;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.converter.JsonMapConverter;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "human_in_the_loop_nodes")
public class HumanInTheLoopNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Lob
    @Column(nullable = false)
    private String userPrompt;

    @Column(nullable = false, length = 50)
    private String answerType;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> answerOptions;

    @Column(nullable = false)
    private Float timeoutSec;

    @Column(nullable = false, length = 100)
    private String timeoutAction;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> defaultAnswer;

    @Column(length = 100)
    private String assignedRole;

    private UUID assignedUserId;

    @Column(nullable = false)
    private Boolean saveResponse;

    public HumanInTheLoopNodeEntity() {
    }

    public UUID getNodeId() {
        return nodeId;
    }

    public void setNodeId(UUID nodeId) {
        this.nodeId = nodeId;
    }

    public NodeEntity getNode() {
        return node;
    }

    public void setNode(NodeEntity node) {
        this.node = node;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public void setUserPrompt(String userPrompt) {
        this.userPrompt = userPrompt;
    }

    public String getAnswerType() {
        return answerType;
    }

    public void setAnswerType(String answerType) {
        this.answerType = answerType;
    }

    public Map<String, Object> getAnswerOptions() {
        return answerOptions;
    }

    public void setAnswerOptions(Map<String, Object> answerOptions) {
        this.answerOptions = answerOptions;
    }

    public Float getTimeoutSec() {
        return timeoutSec;
    }

    public void setTimeoutSec(Float timeoutSec) {
        this.timeoutSec = timeoutSec;
    }

    public String getTimeoutAction() {
        return timeoutAction;
    }

    public void setTimeoutAction(String timeoutAction) {
        this.timeoutAction = timeoutAction;
    }

    public Map<String, Object> getDefaultAnswer() {
        return defaultAnswer;
    }

    public void setDefaultAnswer(Map<String, Object> defaultAnswer) {
        this.defaultAnswer = defaultAnswer;
    }

    public String getAssignedRole() {
        return assignedRole;
    }

    public void setAssignedRole(String assignedRole) {
        this.assignedRole = assignedRole;
    }

    public UUID getAssignedUserId() {
        return assignedUserId;
    }

    public void setAssignedUserId(UUID assignedUserId) {
        this.assignedUserId = assignedUserId;
    }

    public Boolean getSaveResponse() {
        return saveResponse;
    }

    public void setSaveResponse(Boolean saveResponse) {
        this.saveResponse = saveResponse;
    }
}
