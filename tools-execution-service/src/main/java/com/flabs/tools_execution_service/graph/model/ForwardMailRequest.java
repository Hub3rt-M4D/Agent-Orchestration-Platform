package com.flabs.tools_execution_service.graph.model;

import java.util.List;

public record ForwardMailRequest(
        List<String> to,
        String comment) {
}
