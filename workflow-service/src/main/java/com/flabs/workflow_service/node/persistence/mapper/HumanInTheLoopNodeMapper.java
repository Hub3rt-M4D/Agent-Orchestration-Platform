package com.flabs.workflow_service.node.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.enums.AnswerType;
import com.flabs.workflow_service.node.domain.model.HumanInTheLoopNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.HumanInTheLoopNodeEntity;

@Component
public class HumanInTheLoopNodeMapper implements SpecializationMapper<HumanInTheLoopNode, HumanInTheLoopNodeEntity> {

    @Override
    public HumanInTheLoopNodeEntity toEntity(HumanInTheLoopNode domain, NodeEntity nodeEntity) {
        HumanInTheLoopNodeEntity entity = new HumanInTheLoopNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(HumanInTheLoopNodeEntity entity, HumanInTheLoopNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public HumanInTheLoopNode toDomain(NodeEntity nodeEntity, HumanInTheLoopNodeEntity entity) {
        AnswerType answerType = NodeMapperUtils.parseEnum(AnswerType.class, entity.getAnswerType());
        return NodeMapperUtils.withId(new HumanInTheLoopNode(
                NodeMapperUtils.fieldsFrom(nodeEntity),
                entity.getUserPrompt(),
                answerType,
                entity.getAnswerOptions(),
                entity.getTimeoutSec() != null ? entity.getTimeoutSec() : 0f,
                entity.getTimeoutAction(),
                entity.getDefaultAnswer(),
                entity.getAssignedRole(),
                entity.getAssignedUserId(),
                entity.getSaveResponse()), nodeEntity);
    }

    private void applyFields(HumanInTheLoopNodeEntity entity, HumanInTheLoopNode domain) {
        entity.setUserPrompt(domain.getUserPrompt());
        entity.setAnswerType(domain.getAnswerType() != null ? domain.getAnswerType().name() : null);
        entity.setAnswerOptions(domain.getAnswerOptions());
        entity.setTimeoutSec(domain.getTimeoutSec());
        entity.setTimeoutAction(domain.getTimeoutAction());
        entity.setDefaultAnswer(domain.getDefaultAnswer());
        entity.setAssignedRole(domain.getAssignedRole());
        entity.setAssignedUserId(domain.getAssignedUserId());
        entity.setSaveResponse(domain.isSaveResponse());
    }
}
