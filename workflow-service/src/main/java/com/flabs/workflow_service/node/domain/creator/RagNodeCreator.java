package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.RagNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class RagNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.RAG_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());

        return new RagNode(fields,
                config.getInt("topK"),
                config.getInt("similarityThreshold"),
                config.getString("reranker"),
                config.getInt("chunkOverlap"),
                config.getMap("scopePermissions"));
    }
}
