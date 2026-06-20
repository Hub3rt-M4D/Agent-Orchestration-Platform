package com.flabs.tools_execution_service.graph.config;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.microsoft.kiota.ApiException;

@RestControllerAdvice
public class GraphExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApiException(ApiException ex) {
        int status = ex.getResponseStatusCode() > 0 ? ex.getResponseStatusCode() : 500;
        return ResponseEntity.status(status)
            .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Graph API error", "status", status));
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<Map<String, Object>> handleRestClientResponseException(RestClientResponseException ex) {
        int status = ex.getStatusCode().value();
        String message = ex.getResponseBodyAsString();
        if (message == null || message.isBlank()) {
            message = ex.getMessage();
        }
        return ResponseEntity.status(status)
                .body(Map.of("error", message != null ? message : "Graph API error", "status", status));
    }

    @ExceptionHandler(org.gitlab4j.api.GitLabApiException.class)
    public ResponseEntity<Map<String, Object>> handleGitLabApiException(org.gitlab4j.api.GitLabApiException ex) {
        int status = ex.getHttpStatus() > 0 ? ex.getHttpStatus() : 500;
        return ResponseEntity.status(status)
            .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "GitLab API error", "status", status));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
            .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Invalid tool request", "status", 400));
    }
}
