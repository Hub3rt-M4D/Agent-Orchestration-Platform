package com.flabs.workflow_service.node.persistence.entity.specialization;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.persistence.converter.JsonMapConverter;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;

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
@Table(name = "code_nodes")
public class CodeNodeEntity {

    @Id
    @Column(name = "node_id")
    private UUID nodeId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "node_id")
    private NodeEntity node;

    @Column(nullable = false, length = 50)
    private String language;

    @Column(nullable = false, length = 100)
    private String runtime;

    @Lob
    @Column(nullable = false)
    private String content;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> inputMapping;

    @Column(name = "output_key", nullable = false, length = 200)
    private String outputKey;

    @Convert(converter = JsonMapConverter.class)
    @Lob
    private Map<String, Object> outputSchema;

    @Column(name = "sandbox_policy_id")
    private UUID sandboxPolicyId;

    public CodeNodeEntity() {
    }

    public UUID getNodeId() {
        return nodeId;
    }

    public void setNodeId(UUID nodeId) {
        this.nodeId = nodeId;
    }

    public NodeEntity getNode() {
        return node;
    }

    public void setNode(NodeEntity node) {
        this.node = node;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getRuntime() {
        return runtime;
    }

    public void setRuntime(String runtime) {
        this.runtime = runtime;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Map<String, Object> getInputMapping() {
        return inputMapping;
    }

    public void setInputMapping(Map<String, Object> inputMapping) {
        this.inputMapping = inputMapping;
    }

    public String getOutputKey() {
        return outputKey;
    }

    public void setOutputKey(String outputKey) {
        this.outputKey = outputKey;
    }

    public Map<String, Object> getOutputSchema() {
        return outputSchema;
    }

    public void setOutputSchema(Map<String, Object> outputSchema) {
        this.outputSchema = outputSchema;
    }

    public UUID getSandboxPolicyId() {
        return sandboxPolicyId;
    }

    public void setSandboxPolicyId(UUID sandboxPolicyId) {
        this.sandboxPolicyId = sandboxPolicyId;
    }
}
