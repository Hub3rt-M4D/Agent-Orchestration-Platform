package com.flabs.workflow_service.node.domain.creator;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.CodeNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class CodeNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.CODE_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());
        CodingLaguageEnum language = CodingLaguageEnum.from(config.getString("language"));

        return new CodeNode(
                fields,
                language,
                config.getOptionalString("runtime"),
                config.getString("content"),
                config.getOptionalStringMap("inputMapping"),
                config.getOptionalString("outputKey"),
                config.getOptionalMap("outputSchema"),
                config.getOptionalUuid("sandboxPolicyId"));
    }
}
