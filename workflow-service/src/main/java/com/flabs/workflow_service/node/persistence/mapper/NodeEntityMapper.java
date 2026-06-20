package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

@Component
public class NodeEntityMapper {

    public NodeEntity toNodeEntity(Node node) {
        NodeEntity entity = new NodeEntity();
        applyCommonFields(entity, node);
        return entity;
    }

    public void updateNodeEntity(NodeEntity entity, Node node) {
        applyCommonFields(entity, node);
    }

    private void applyCommonFields(NodeEntity entity, Node node) {
        entity.setName(node.getName());
        entity.setType(node.getType());
        entity.setPositionX(node.getPositionX());
        entity.setPositionY(node.getPositionY());
        entity.setDescription(node.getDescription());
        entity.setEnabled(node.isEnabled());
        entity.setTimeout(node.getTimeout());
        entity.setMaxRetries(node.getMaxRetries());
        entity.setRetryDelay(node.getRetryDelay());
    }
}
