package com.flabs.workflow_service.node.persistence.mapper;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

public interface SpecializationMapper<D extends Node, E> {

    E toEntity(D domain, NodeEntity nodeEntity);

    void updateEntity(E entity, D domain);

    D toDomain(NodeEntity nodeEntity, E entity);
}
