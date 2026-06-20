package com.flabs.execution_service.config;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GoogleAiConfig {

    private final ExecutionProperties properties;

    public GoogleAiConfig(ExecutionProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        if (!properties.getAi().isRequireApiKey()) {
            return;
        }
        // google-genai reads the API key from the process environment.
        if (System.getenv("GOOGLE_API_KEY") == null && System.getenv("GEMINI_API_KEY") == null) {
            throw new IllegalStateException(
                    "GOOGLE_API_KEY environment variable is not set. " +
                    "Start the execution-service with: GOOGLE_API_KEY=<key> java -jar execution-service.jar");
        }
    }
}
