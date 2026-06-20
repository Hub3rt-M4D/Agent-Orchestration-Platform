package com.flabs.workflow_service.node.web;

import java.util.Map;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.enums.NodeType;

public class CreateNodeRequest {
    private NodeType type;
    private String name;
    private int positionX;
    private int positionY;
    private String description;
    private boolean enabled;
    private int timeout;
    private int maxRetries;
    private int retryDelay;
    private UUID workflow_id;
    private Map<String, Object> config;

    public CreateNodeRequest() {
    }

    public CreateNodeRequest(
            NodeType type,
            String name,
            Integer positionX,
            Integer positionY,
            String description,
            Boolean enabled,
            Integer timeout,
            Integer maxRetries,
            Integer retryDelay,
            UUID workflow_id,
            Map<String, Object> config) {
        this.type = type;
        this.name = name;
        this.positionX = positionX;
        this.positionY = positionY;
        this.description = description;
        this.enabled = enabled;
        this.timeout = timeout;
        this.maxRetries = maxRetries;
        this.retryDelay = retryDelay;
        this.workflow_id = workflow_id;
        this.config = config;
    }

    public NodeType getType() {
        return type;
    }

    public void setType(NodeType type) {
        this.type = type;
    }

    public UUID getWorkflowId(){
        return this.workflow_id;
    }

    public void setWorkflowId(UUID workflow_id){
        this.workflow_id = workflow_id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getPositionX() {
        return positionX;
    }

    public void setPositionX(int positionX) {
        this.positionX = positionX;
    }

    public int getPositionY() {
        return positionY;
    }

    public void setPositionY(int positionY) {
        this.positionY = positionY;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public int getRetryDelay() {
        return retryDelay;
    }

    public void setRetryDelay(int retryDelay) {
        this.retryDelay = retryDelay;
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public void setConfig(Map<String, Object> config) {
        this.config = config;
    }
}
