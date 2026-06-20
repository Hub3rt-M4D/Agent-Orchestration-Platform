package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.model.ToolNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.ToolNodeEntity;

@Component
public class ToolNodeMapper implements SpecializationMapper<ToolNode, ToolNodeEntity> {

    @Override
    public ToolNodeEntity toEntity(ToolNode domain, NodeEntity nodeEntity) {
        ToolNodeEntity entity = new ToolNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(ToolNodeEntity entity, ToolNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public ToolNode toDomain(NodeEntity nodeEntity, ToolNodeEntity entity) {
        return NodeMapperUtils.withId(
                new ToolNode(
                        NodeMapperUtils.fieldsFrom(nodeEntity),
                        entity.getServerIds(),
                        entity.getModel(),
                        entity.getInstructions(),
                        entity.getOutputKey(),
                        entity.getToolNamesByServer()),
                nodeEntity);
    }

    private void applyFields(ToolNodeEntity entity, ToolNode domain) {
        entity.setServerIds(domain.getServerIds());
        entity.setToolNamesByServer(domain.getToolNamesByServer());
        entity.setModel(domain.getModel());
        entity.setInstructions(domain.getInstructions());
        entity.setOutputKey(domain.getOutputKey());
    }
}
