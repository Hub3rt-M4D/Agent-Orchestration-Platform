package com.flabs.mcp_registry_service.server;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class McpExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<McpErrorResponse> handleResponseStatus(ResponseStatusException ex) {
        HttpStatusCode statusCode = ex.getStatusCode();
        int status = statusCode.value();
        String error = HttpStatus.resolve(status) == null
                ? "Error"
                : HttpStatus.resolve(status).getReasonPhrase();
        String message = ex.getReason() == null || ex.getReason().isBlank()
                ? error
                : ex.getReason();

        return ResponseEntity.status(statusCode)
                .body(McpErrorResponse.of(error, message, status));
    }
}
