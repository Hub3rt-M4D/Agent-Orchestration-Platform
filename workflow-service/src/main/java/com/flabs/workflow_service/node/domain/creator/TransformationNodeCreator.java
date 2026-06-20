package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TransformationType;
import com.flabs.workflow_service.node.domain.model.TransformationNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class TransformationNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.TRANSFORMATION_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());

        return new TransformationNode(fields,
                config.getEnum("transformationType", TransformationType.class),
                config.getString("expression"),
                config.getMap("inputSchema"),
                config.getMap("outputSchema"));
    }
}
