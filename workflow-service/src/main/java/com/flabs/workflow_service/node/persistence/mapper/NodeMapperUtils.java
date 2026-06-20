package com.flabs.workflow_service.node.persistence.mapper;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

final class NodeMapperUtils {

    private NodeMapperUtils() {
    }

    static NodeFields fieldsFrom(NodeEntity entity) {
        return new NodeFields(
                entity.getName(),
                entity.getPositionX(),
                entity.getPositionY(),
                entity.getDescription(),
                entity.getEnabled(),
                entity.getTimeout(),
                entity.getMaxRetries(),
                entity.getRetryDelay());
    }

    static <T extends Node> T withId(T node, NodeEntity entity) {
        node.setId(entity.getId());
        return node;
    }

    static <E extends Enum<E>> E parseEnum(Class<E> enumClass, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Enum.valueOf(enumClass, value);
    }
}
