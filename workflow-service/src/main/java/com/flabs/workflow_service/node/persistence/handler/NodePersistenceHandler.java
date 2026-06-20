package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

public interface NodePersistenceHandler {

    NodeType getType();

    void save(Node domain, NodeEntity nodeEntity);

    Node load(NodeEntity nodeEntity);

    void update(Node domain, NodeEntity nodeEntity);

    void delete(UUID id);
}
