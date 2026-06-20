package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.model.DecisionNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.DecisionNodeEntity;

@Component
public class DecisionNodeMapper implements SpecializationMapper<DecisionNode, DecisionNodeEntity> {

    @Override
    public DecisionNodeEntity toEntity(DecisionNode domain, NodeEntity nodeEntity) {
        DecisionNodeEntity entity = new DecisionNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(DecisionNodeEntity entity, DecisionNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public DecisionNode toDomain(NodeEntity nodeEntity, DecisionNodeEntity entity) {
        return NodeMapperUtils.withId(
                new DecisionNode(NodeMapperUtils.fieldsFrom(nodeEntity),
                        entity.getExpression(),
                        entity.getMode()),
                nodeEntity);
    }

    private void applyFields(DecisionNodeEntity entity, DecisionNode domain) {
        entity.setExpression(domain.getExpression());
        entity.setMode(domain.getMode());
    }
}
