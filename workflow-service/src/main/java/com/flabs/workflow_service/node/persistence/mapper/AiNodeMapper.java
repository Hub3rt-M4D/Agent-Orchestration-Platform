package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.model.AiNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.AiNodeEntity;

@Component
public class AiNodeMapper implements SpecializationMapper<AiNode, AiNodeEntity> {

    @Override
    public AiNodeEntity toEntity(AiNode domain, NodeEntity nodeEntity) {
        AiNodeEntity entity = new AiNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(AiNodeEntity entity, AiNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public AiNode toDomain(NodeEntity nodeEntity, AiNodeEntity entity) {
        return NodeMapperUtils.withId(new AiNode(
                NodeMapperUtils.fieldsFrom(nodeEntity),
                entity.getModelId(),
                entity.getPromptTemplate(),
                entity.getTemperature(),
                entity.getTopP(),
                entity.getMaxTokens(),
                entity.getFrequencyPenalty(),
                entity.getPresencePenalty(),
                entity.getOutputSchema(),
                entity.getForceStructure(),
                entity.getUseTools(),
                entity.getUseMemory(),
                entity.getOutputKey()), nodeEntity);
    }

    private void applyFields(AiNodeEntity entity, AiNode domain) {
        entity.setModelId(domain.getModelId());
        entity.setPromptTemplate(domain.getPromptTemplate());
        entity.setTemperature(domain.getTemperature());
        entity.setTopP(domain.getTopP());
        entity.setMaxTokens(domain.getMaxTokens());
        entity.setFrequencyPenalty(domain.getFrequencyPenalty());
        entity.setPresencePenalty(domain.getPresencePenalty());
        entity.setOutputSchema(domain.getOutputSchema());
        entity.setForceStructure(domain.isForceStructure());
        entity.setUseTools(domain.isUseTools());
        entity.setUseMemory(domain.isUseMemory());
        entity.setOutputKey(domain.getOutputKey());
    }
}
