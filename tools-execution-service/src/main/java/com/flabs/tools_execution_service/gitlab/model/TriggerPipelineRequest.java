package com.flabs.tools_execution_service.gitlab.model;

import java.util.Map;

public record TriggerPipelineRequest(
        String ref,
        Map<String, String> variables) {
}
