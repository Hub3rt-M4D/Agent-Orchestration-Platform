package com.flabs.workflow_service.node.persistence.entity.specialization;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.converter.JsonUuidListConverter;
import com.flabs.workflow_service.node.persistence.converter.JsonMapConverter;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tool_nodes")
public class ToolNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Convert(converter = JsonUuidListConverter.class)
    @Lob
    @Column(name = "server_ids")
    private List<UUID> serverIds;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    @Column(name = "tool_names_by_server")
    private Map<String, Object> toolNamesByServer;

    @Column(name = "model", length = 255)
    private String model;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "output_key", length = 255)
    private String outputKey;

    public ToolNodeEntity() {}

    public UUID getNodeId() { return nodeId; }
    public void setNodeId(UUID nodeId) { this.nodeId = nodeId; }

    public NodeEntity getNode() { return node; }
    public void setNode(NodeEntity node) { this.node = node; }

    public List<UUID> getServerIds() { return serverIds; }
    public void setServerIds(List<UUID> serverIds) { this.serverIds = serverIds; }

    public Map<String, Object> getToolNamesByServer() { return toolNamesByServer; }
    public void setToolNamesByServer(Map<String, Object> toolNamesByServer) {
        this.toolNamesByServer = toolNamesByServer;
    }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }

    public String getOutputKey() { return outputKey; }
    public void setOutputKey(String outputKey) { this.outputKey = outputKey; }
}
