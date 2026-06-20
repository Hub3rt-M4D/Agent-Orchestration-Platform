package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.AiNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class AiNodeCreator extends NodeCreator {

    @Override 
    public NodeType getType() {
        return NodeType.AI_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());

        return new AiNode(
                fields,
                config.getUuid("modelId"),
                config.getOptionalString("promptTemplate"),
                config.getInt("temperature"),
                config.getInt("topP"),
                config.getInt("maxTokens"),
                config.getInt("frequencyPenalty"),
                config.getInt("presencePenalty"),
                config.getOptionalMap("outputSchema"),
                config.getBoolean("forceStructure"),
                config.getBoolean("useTools"),
                config.getBoolean("useMemory"),
                config.getOptionalString("outputKey"));
    }
}
