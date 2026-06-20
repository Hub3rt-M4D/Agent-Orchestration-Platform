package com.flabs.compile_service.model.compiled;

public record RetryPolicy(
        int maxRetries,
        long retryDelayMs) {

    public static RetryPolicy none() {
        return new RetryPolicy(0, 0);
    }
}
