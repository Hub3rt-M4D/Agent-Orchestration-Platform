package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.enums.TransformationType;
import com.flabs.workflow_service.node.domain.model.TransformationNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.TransformationNodeEntity;

@Component
public class TransformationNodeMapper implements SpecializationMapper<TransformationNode, TransformationNodeEntity> {

    @Override
    public TransformationNodeEntity toEntity(TransformationNode domain, NodeEntity nodeEntity) {
        TransformationNodeEntity entity = new TransformationNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(TransformationNodeEntity entity, TransformationNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public TransformationNode toDomain(NodeEntity nodeEntity, TransformationNodeEntity entity) {
        TransformationType type = NodeMapperUtils.parseEnum(TransformationType.class, entity.getTransformationType());
        return NodeMapperUtils.withId(
                new TransformationNode(NodeMapperUtils.fieldsFrom(nodeEntity),
                        type,
                        entity.getExpression(),
                        entity.getInputSchema(),
                        entity.getOutputSchema()),
                nodeEntity);
    }

    private void applyFields(TransformationNodeEntity entity, TransformationNode domain) {
        entity.setTransformationType(
                domain.getTransformationType() != null ? domain.getTransformationType().name() : null);
        entity.setExpression(domain.getExpression());
        entity.setInputSchema(domain.getInputSchema());
        entity.setOutputSchema(domain.getOutputSchema());
    }
}
