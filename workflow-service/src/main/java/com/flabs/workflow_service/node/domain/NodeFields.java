package com.flabs.workflow_service.node.domain;

import com.flabs.workflow_service.node.web.CreateNodeRequest;

public record NodeFields(
        String name,
        int positionX,
        int positionY,
        String description,
        boolean enabled,
        int timeout,
        int maxRetries,
        int retryDelay) {

    public static NodeFields from(CreateNodeRequest request) {
        return new NodeFields(
                request.getName(),
                request.getPositionX(),
                request.getPositionY(),
                request.getDescription(),
                request.isEnabled(),
                request.getTimeout(),
                request.getMaxRetries(),
                request.getRetryDelay());
    }
}
