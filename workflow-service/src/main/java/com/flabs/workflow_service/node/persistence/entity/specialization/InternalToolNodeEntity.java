package com.flabs.workflow_service.node.persistence.entity.specialization;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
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
@Table(name = "internal_tool_nodes")
public class InternalToolNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Column(name = "application", nullable = false, length = 64)
    private String application;

    @Column(name = "tool_name", nullable = false, length = 255)
    private String toolName;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> inputMapping;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> outputMapping;

    @Column(name = "output_key", length = 255)
    private String outputKey;

    public InternalToolNodeEntity() {}

    public UUID getNodeId() { return nodeId; }
    public void setNodeId(UUID nodeId) { this.nodeId = nodeId; }

    public NodeEntity getNode() { return node; }
    public void setNode(NodeEntity node) { this.node = node; }

    public String getApplication() { return application; }
    public void setApplication(String application) { this.application = application; }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public Map<String, Object> getInputMapping() { return inputMapping; }
    public void setInputMapping(Map<String, Object> inputMapping) { this.inputMapping = inputMapping; }

    public Map<String, Object> getOutputMapping() { return outputMapping; }
    public void setOutputMapping(Map<String, Object> outputMapping) { this.outputMapping = outputMapping; }

    public String getOutputKey() { return outputKey; }
    public void setOutputKey(String outputKey) { this.outputKey = outputKey; }
}
