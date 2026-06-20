package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.model.RagNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.RagNodeEntity;

@Component
public class RagNodeMapper implements SpecializationMapper<RagNode, RagNodeEntity> {

    @Override
    public RagNodeEntity toEntity(RagNode domain, NodeEntity nodeEntity) {
        RagNodeEntity entity = new RagNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(RagNodeEntity entity, RagNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public RagNode toDomain(NodeEntity nodeEntity, RagNodeEntity entity) {
        return NodeMapperUtils.withId(
                new RagNode(NodeMapperUtils.fieldsFrom(nodeEntity),
                        entity.getTopK(),
                        entity.getSimilarityTreshold(),
                        entity.getReranker(),
                        entity.getChunkOverlap(),
                        entity.getScopePermissions()),
                nodeEntity);
    }

    private void applyFields(RagNodeEntity entity, RagNode domain) {
        entity.setTopK(domain.getTopK());
        entity.setSimilarityTreshold(domain.getSimilarityThreshold());
        entity.setReranker(domain.getReranker());
        entity.setChunkOverlap(domain.getChunkOverlap());
        entity.setScopePermissions(domain.getScopePermissions());
    }
}
