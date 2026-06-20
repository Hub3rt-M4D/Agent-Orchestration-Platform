package com.flabs.execution_service.model.compiled;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

public record CompiledNode(
        UUID id,
        CompiledNodeType type,
        String name,
        String description,
        boolean enabled,
        long timeoutMs,
        RetryPolicy retryPolicy,
        Map<String, String> inputMapping,
        Map<String, String> outputMapping,
        Map<String, Object> spec) {

    public CompiledNode {
        retryPolicy = retryPolicy == null ? RetryPolicy.none() : retryPolicy;
        inputMapping = inputMapping == null ? Map.of() : Map.copyOf(inputMapping);
        outputMapping = outputMapping == null ? Map.of() : Map.copyOf(outputMapping);
        spec = spec == null ? Map.of() : Map.copyOf(spec);
    }

    public Duration timeoutDuration() {
        return Duration.ofMillis(timeoutMs > 0 ? timeoutMs : 30_000);
    }
}
