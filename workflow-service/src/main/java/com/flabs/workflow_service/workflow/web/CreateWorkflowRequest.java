package com.flabs.workflow_service.workflow.web;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.workflow.domain.enums.WorkflowStatus;

public class CreateWorkflowRequest {

    private UUID proyectoId;
    private UUID agenteId;
    private UUID creadoPor;
    private String nombre;
    private String descripcion;
    private int version;
    private WorkflowStatus estado;
    private TriggerType triggerType;
    private String cronExpression;
    private String webhookSecret;
    private Map<String, Object> adjacencyMatrix;

    public UUID getProyectoId() {
        return proyectoId;
    }

    public void setProyectoId(UUID proyectoId) {
        this.proyectoId = proyectoId;
    }

    public UUID getAgenteId() {
        return agenteId;
    }

    public void setAgenteId(UUID agenteId) {
        this.agenteId = agenteId;
    }

    public UUID getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(UUID creadoPor) {
        this.creadoPor = creadoPor;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public WorkflowStatus getEstado() {
        return estado;
    }

    public void setEstado(WorkflowStatus estado) {
        this.estado = estado;
    }

    public TriggerType getTriggerType() {
        return triggerType;
    }

    public void setTriggerType(TriggerType triggerType) {
        this.triggerType = triggerType;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public String getWebhookSecret() {
        return webhookSecret;
    }

    public void setWebhookSecret(String webhookSecret) {
        this.webhookSecret = webhookSecret;
    }

    public Map<String, Object> getAdjacencyMatrix() {
        return adjacencyMatrix;
    }

    public void setAdjacencyMatrix(Map<String, Object> adjacencyMatrix) {
        this.adjacencyMatrix = adjacencyMatrix;
    }
}
