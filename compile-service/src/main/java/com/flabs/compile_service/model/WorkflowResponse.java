package com.flabs.compile_service.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class WorkflowResponse {

    private UUID id;
    private UUID proyectoId;
    private UUID agenteId;
    private UUID creadoPor;
    private String nombre;
    private String descripcion;
    private int version;
    private WorkflowStatus estado;
    private String triggerType;
    private String cronExpression;
    /** Adjacency matrix representing the graph edges between nodes */
    private Map<String, Object> adjacencyMatrix;
    private List<UUID> nodeIds;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getProyectoId() { return proyectoId; }
    public void setProyectoId(UUID proyectoId) { this.proyectoId = proyectoId; }

    public UUID getAgenteId() { return agenteId; }
    public void setAgenteId(UUID agenteId) { this.agenteId = agenteId; }

    public UUID getCreadoPor() { return creadoPor; }
    public void setCreadoPor(UUID creadoPor) { this.creadoPor = creadoPor; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public WorkflowStatus getEstado() { return estado; }
    public void setEstado(WorkflowStatus estado) { this.estado = estado; }

    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }

    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public Map<String, Object> getAdjacencyMatrix() { return adjacencyMatrix; }
    public void setAdjacencyMatrix(Map<String, Object> adjacencyMatrix) { this.adjacencyMatrix = adjacencyMatrix; }

    public List<UUID> getNodeIds() { return nodeIds; }
    public void setNodeIds(List<UUID> nodeIds) { this.nodeIds = nodeIds; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
