package com.flabs.workflow_service.node.domain.model;

import java.util.Map;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class RagNode extends Node {

    @Min(1) @Max(100)
    private final int topK;
    @Min(0) @Max(100)
    private final int similarityThreshold; // percentage (0-100)
    @Size(max = 100)
    private final String reranker;
    @Min(0) @Max(10000)
    private final int chunkOverlap;
    private final Map<String, Object> scopePermissions;

    public RagNode(
            NodeFields fields,
            int topK,
            int similarityThreshold,
            String reranker,
            int chunkOverlap,
            Map<String, Object> scopePermissions) {
        super(NodeType.RAG_NODE, fields);

        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
        this.reranker = reranker;
        this.chunkOverlap = chunkOverlap;
        this.scopePermissions = scopePermissions;
    }

    public int getTopK() {
        return topK;
    }

    public int getSimilarityThreshold() {
        return similarityThreshold;
    }

    public String getReranker() {
        return reranker;
    }

    public int getChunkOverlap() {
        return chunkOverlap;
    }

    public Map<String, Object> getScopePermissions() {
        return scopePermissions;
    }
}
