package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.model.InternalToolNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.InternalToolNodeEntity;

@Component
public class InternalToolNodeMapper implements SpecializationMapper<InternalToolNode, InternalToolNodeEntity> {

    @Override
    public InternalToolNodeEntity toEntity(InternalToolNode domain, NodeEntity nodeEntity) {
        InternalToolNodeEntity entity = new InternalToolNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(InternalToolNodeEntity entity, InternalToolNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public InternalToolNode toDomain(NodeEntity nodeEntity, InternalToolNodeEntity entity) {
        return NodeMapperUtils.withId(
                new InternalToolNode(
                        NodeMapperUtils.fieldsFrom(nodeEntity),
                        entity.getApplication(),
                        entity.getToolName(),
                        entity.getInputMapping(),
                        entity.getOutputMapping(),
                        entity.getOutputKey()),
                nodeEntity);
    }

    private void applyFields(InternalToolNodeEntity entity, InternalToolNode domain) {
        entity.setApplication(domain.getApplication());
        entity.setToolName(domain.getToolName());
        entity.setInputMapping(domain.getInputMapping());
        entity.setOutputMapping(domain.getOutputMapping());
        entity.setOutputKey(domain.getOutputKey());
    }
}
