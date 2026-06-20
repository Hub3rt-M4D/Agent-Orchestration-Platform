package com.flabs.execution_service.model.compiled;

import java.time.Duration;

public record RetryPolicy(
        int maxRetries,
        long retryDelayMs) {

    public static RetryPolicy none() {
        return new RetryPolicy(0, 0);
    }

    public Duration retryDelay() {
        return Duration.ofMillis(retryDelayMs);
    }
}
