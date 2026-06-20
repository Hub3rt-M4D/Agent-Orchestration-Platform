package com.flabs.workflow_service.node.domain.creator;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

public abstract class NodeCreator {

    public abstract NodeType getType();

    public final Node create(CreateNodeRequest request) {
        return createNode(request, NodeFields.from(request));
    }

    protected abstract Node createNode(CreateNodeRequest request, NodeFields fields);
}
