package com.flabs.workflow_service.node.domain;

import java.util.UUID;

import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public abstract class Node {
    private UUID id;
    @NotBlank @Size(min=2, max = 100)
    private final String name;
    @NotNull
    private final NodeType type;
    @Min(0)
    private final int positionX;
    @Min(0)
    private final int positionY;
    @Size(max = 5000)
    private final String description;
    private final boolean enabled;
    @Min(0) @Max(3600)
    private final int timeout;
    @Min(0) @Max(25)
    private final int maxRetries;
    @Min(0) @Max(3600)
    private final int retryDelay;

    protected Node(NodeType type, NodeFields fields) {
        this.type = type;
        this.name = fields.name();
        this.positionX = fields.positionX();
        this.positionY = fields.positionY();
        this.description = fields.description();
        this.enabled = fields.enabled();
        this.timeout = fields.timeout();
        this.maxRetries = fields.maxRetries();
        this.retryDelay = fields.retryDelay();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public NodeType getType() {
        return type;
    }

    public int getPositionX() {
        return positionX;
    }

    public int getPositionY() {
        return positionY;
    }

    public String getDescription() {
        return description;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getTimeout() {
        return timeout;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public int getRetryDelay() {
        return retryDelay;
    }

    @Override
    public String toString() {
        return "Node{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", type=" + type +
                ", positionX=" + positionX +
                ", positionY=" + positionY +
                ", description='" + description + '\'' +
                ", enabled=" + enabled +
                ", timeout=" + timeout +
                ", maxRetries=" + maxRetries +
                ", retryDelay=" + retryDelay +
                '}';
    }
}
