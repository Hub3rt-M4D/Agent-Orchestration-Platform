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
@Table(name = "rag_nodes")
public class RagNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Column(nullable = false)
    private Integer topK;

    @Column(nullable = false)
    private Integer similarityTreshold;

    @Column(length = 100)
    private String reranker;

    @Column(nullable = false)
    private Integer chunkOverlap;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> scopePermissions;

    public RagNodeEntity() {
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

    public Integer getTopK() {
        return topK;
    }

    public void setTopK(Integer topK) {
        this.topK = topK;
    }

    public Integer getSimilarityTreshold() {
        return similarityTreshold;
    }

    public void setSimilarityTreshold(Integer similarityTreshold) {
        this.similarityTreshold = similarityTreshold;
    }

    public String getReranker() {
        return reranker;
    }

    public void setReranker(String reranker) {
        this.reranker = reranker;
    }

    public Integer getChunkOverlap() {
        return chunkOverlap;
    }

    public void setChunkOverlap(Integer chunkOverlap) {
        this.chunkOverlap = chunkOverlap;
    }

    public Map<String, Object> getScopePermissions() {
        return scopePermissions;
    }

    public void setScopePermissions(Map<String, Object> scopePermissions) {
        this.scopePermissions = scopePermissions;
    }
}
