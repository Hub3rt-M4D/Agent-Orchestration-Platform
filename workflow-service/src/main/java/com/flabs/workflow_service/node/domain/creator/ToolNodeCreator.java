package com.flabs.workflow_service.node.domain.creator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeConfigReader;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.ToolNode;
import com.flabs.workflow_service.node.web.CreateNodeRequest;

@Component
public class ToolNodeCreator extends NodeCreator {

    @Override
    public NodeType getType() {
        return NodeType.TOOL_NODE;
    }

    @Override
    protected Node createNode(CreateNodeRequest request, NodeFields fields) {
        NodeConfigReader config = new NodeConfigReader(request.getConfig());
        List<UUID> serverIds = new ArrayList<>(config.getOptionalUuidList("serverIds"));
        Map<String, Object> toolNamesByServer = new LinkedHashMap<>(
                config.getOptionalMap("toolNamesByServer") != null
                        ? config.getOptionalMap("toolNamesByServer")
                        : Map.of());

        UUID legacyServerId = config.getOptionalUuid("serverId");
        String legacyToolName = config.getOptionalString("toolName");
        if (legacyServerId != null && !serverIds.contains(legacyServerId)) {
            serverIds.add(legacyServerId);
        }
        if (legacyServerId != null && legacyToolName != null && !legacyToolName.isBlank()
                && !toolNamesByServer.containsKey(legacyServerId.toString())) {
            toolNamesByServer.put(legacyServerId.toString(), List.of(legacyToolName));
        }

        return new ToolNode(fields,
                serverIds,
                config.getOptionalString("model"),
                config.getOptionalString("instructions"),
                config.getOptionalString("outputKey"),
                toolNamesByServer);
    }
}
