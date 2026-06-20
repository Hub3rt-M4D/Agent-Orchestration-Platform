package com.flabs.workflow_service.node.exceptions;

import com.flabs.workflow_service.shared.exceptions.BadRequestException;

public class InvalidNodeTypeException extends BadRequestException {
    public InvalidNodeTypeException(String message) {
        super(message, "INVALID_NODE_TYPE");
    }
}