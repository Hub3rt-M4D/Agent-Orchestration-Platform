package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.model.ParallelExecutionNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.ParallelExecutionNodeEntity;

@Component
public class ParallelExecutionNodeMapper implements SpecializationMapper<ParallelExecutionNode, ParallelExecutionNodeEntity> {

    @Override
    public ParallelExecutionNodeEntity toEntity(ParallelExecutionNode domain, NodeEntity nodeEntity) {
        ParallelExecutionNodeEntity entity = new ParallelExecutionNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(ParallelExecutionNodeEntity entity, ParallelExecutionNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public ParallelExecutionNode toDomain(NodeEntity nodeEntity, ParallelExecutionNodeEntity entity) {
        return NodeMapperUtils.withId(
                new ParallelExecutionNode(
                        NodeMapperUtils.fieldsFrom(nodeEntity),
                        entity.getExecutionNodes()),
                nodeEntity);
    }

    private void applyFields(ParallelExecutionNodeEntity entity, ParallelExecutionNode domain) {
        entity.setExecutionNodes(domain.getExecutionNodes());
    }
}
