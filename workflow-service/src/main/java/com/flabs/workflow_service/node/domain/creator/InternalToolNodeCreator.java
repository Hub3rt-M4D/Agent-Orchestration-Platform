package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.InternalToolNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class InternalToolNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.INTERNAL_TOOL_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());

        return new InternalToolNode(fields,
                resolveApplication(config),
                config.getString("toolName"),
                config.getMap("inputMapping"),
                config.getMap("outputMapping"),
                config.getOptionalString("outputKey"));
    }

    private String resolveApplication(NodeConfigReader config) {
        String application = config.getString("application").trim().toUpperCase().replace('-', '_');
        if ("GITLAB".equals(application) || "MICROSOFT_GRAPH".equals(application)) {
            return application;
        }
        throw new IllegalArgumentException("Unsupported tool application: " + application);
    }
}
