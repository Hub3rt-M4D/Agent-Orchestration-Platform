package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.DecisionNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class DecisionNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.DECISION_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());

        return new DecisionNode(fields,
                config.getString("expression"),
                config.getString("mode"));
    }
}
