package com.flabs.workflow_service.workflow.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.workflow.domain.Workflow;
import com.flabs.workflow_service.workflow.domain.enums.WorkflowStatus;
import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;

@Component
public class WorkflowEntityMapper {

    public WorkflowEntity toEntity(Workflow workflow) {
        WorkflowEntity entity = new WorkflowEntity();
        applyFields(entity, workflow);
        return entity;
    }

    public void updateEntity(WorkflowEntity entity, Workflow workflow) {
        applyFields(entity, workflow);
    }

    private void applyFields(WorkflowEntity entity, Workflow workflow) {
        entity.setProyectoId(workflow.getProyectoId());
        entity.setAgenteId(workflow.getAgenteId());
        entity.setCreadoPor(workflow.getCreadoPor());
        entity.setNombre(workflow.getNombre());
        entity.setDescripcion(workflow.getDescripcion());
        entity.setVersion(workflow.getVersion());
        entity.setEstado(workflow.getEstado() != null ? workflow.getEstado().name() : null);
        entity.setTriggerType(workflow.getTriggerType() != null ? workflow.getTriggerType().name() : null);
        entity.setCronExpression(workflow.getCronExpression());
        entity.setWebhookSecret(workflow.getWebhookSecret());
        entity.setAdjacencyMatrix(workflow.getAdjacencyMatrix());
    }

    public Workflow toDomain(WorkflowEntity entity) {
        Workflow workflow = new Workflow();
        workflow.setId(entity.getId());
        workflow.setProyectoId(entity.getProyectoId());
        workflow.setAgenteId(entity.getAgenteId());
        workflow.setCreadoPor(entity.getCreadoPor());
        workflow.setNombre(entity.getNombre());
        workflow.setDescripcion(entity.getDescripcion());
        workflow.setVersion(entity.getVersion() != null ? entity.getVersion() : 0);
        workflow.setEstado(parseEnum(WorkflowStatus.class, entity.getEstado()));
        workflow.setTriggerType(parseEnum(TriggerType.class, entity.getTriggerType()));
        workflow.setCronExpression(entity.getCronExpression());
        workflow.setWebhookSecret(entity.getWebhookSecret());
        workflow.setAdjacencyMatrix(entity.getAdjacencyMatrix());
        workflow.setCreatedAt(entity.getCreatedAt());
        workflow.setUpdatedAt(entity.getUpdatedAt());
        if (entity.getNodes() != null) {
            workflow.setNodeIds(entity.getNodes().stream()
                    .map(n -> n.getId())
                    .toList());
        }
        return workflow;
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumClass, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Enum.valueOf(enumClass, value);
    }
}
