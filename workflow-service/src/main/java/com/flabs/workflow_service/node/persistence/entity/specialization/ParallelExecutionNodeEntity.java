package com.flabs.workflow_service.node.persistence.entity.specialization;

import java.util.List;
import java.util.UUID;

import com.flabs.workflow_service.node.persistence.converter.JsonUuidListConverter;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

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
@Table(name = "parallel_execution_nodes")
public class ParallelExecutionNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Convert(converter = JsonUuidListConverter.class)
    @Lob
    @Column(nullable = false)
    private List<UUID> executionNodes;

    public ParallelExecutionNodeEntity() {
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

    public List<UUID> getExecutionNodes() {
        return executionNodes;
    }

    public void setExecutionNodes(List<UUID> executionNodes) {
        this.executionNodes = executionNodes;
    }
}
