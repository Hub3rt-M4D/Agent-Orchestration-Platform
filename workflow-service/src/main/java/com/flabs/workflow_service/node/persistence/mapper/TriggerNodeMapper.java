package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.node.domain.model.TriggerNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.TriggerNodeEntity;

@Component
public class TriggerNodeMapper implements SpecializationMapper<TriggerNode, TriggerNodeEntity> {

    @Override
    public TriggerNodeEntity toEntity(TriggerNode domain, NodeEntity nodeEntity) {
        TriggerNodeEntity entity = new TriggerNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(TriggerNodeEntity entity, TriggerNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public TriggerNode toDomain(NodeEntity nodeEntity, TriggerNodeEntity entity) {
        TriggerType triggerType = NodeMapperUtils.parseEnum(TriggerType.class, entity.getTriggerType());
        return NodeMapperUtils.withId(
                new TriggerNode(NodeMapperUtils.fieldsFrom(nodeEntity), triggerType, entity.getConfig()),
                nodeEntity);
    }

    private void applyFields(TriggerNodeEntity entity, TriggerNode domain) {
        entity.setTriggerType(domain.getTriggerType() != null ? domain.getTriggerType().name() : null);
        entity.setConfig(domain.getConfig());
    }
}
