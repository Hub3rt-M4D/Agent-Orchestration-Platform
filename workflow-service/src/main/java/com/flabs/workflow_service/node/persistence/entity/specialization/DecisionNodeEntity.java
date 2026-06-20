package com.flabs.workflow_service.node.persistence.entity.specialization;

import java.util.UUID;

import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "decision_nodes")
public class DecisionNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Column(nullable = false, length = 2000)
    private String expression;

    @Column(nullable = false, length = 100)
    private String mode;

    public DecisionNodeEntity() {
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

    public String getExpression() {
        return expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
