package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.AnswerType;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.HumanInTheLoopNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class HumanInTheLoopNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.HUMAN_IN_THE_LOOP_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());

        return new HumanInTheLoopNode(
                fields,
                config.getString("userPrompt"),
                config.getEnum("answerType", AnswerType.class),
                config.getMap("answerOptions"),
                config.getFloat("timeoutSec"),
                config.getString("timeoutAction"),
                config.getMap("defaultAnswer"),
                config.getString("assignedRole"),
                config.getOptionalUuid("assignedUserId"),
                config.getBoolean("saveResponse"));
    }
}
