package com.flabs.execution_service.exceptions;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ExecutionExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ExecutionExceptionHandler.class);

    @ExceptionHandler(AiFirewallExecutionException.class)
    public ResponseEntity<Map<String, Object>> handleAiFirewall(AiFirewallExecutionException ex) {
        log.warn("AI Firewall bloqueo la ejecucion: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("errorCode", "AI_FIREWALL_BLOCKED");
        body.put("message", ex.getMessage());
        body.put("status", HttpStatus.UNPROCESSABLE_CONTENT.value());
        body.put("timestamp", Instant.now().toString());
        if (ex.getSecurityEvent() != null) {
            body.put("securityEvent", ex.getSecurityEvent());
        }
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(body);
    }

    @ExceptionHandler(ProviderApiExecutionException.class)
    public ResponseEntity<Map<String, Object>> handleProviderApi(ProviderApiExecutionException ex) {
        log.warn("{} API rechazo la ejecucion status={} code={} message={}",
                ex.provider(), ex.status().value(), ex.errorCode(), firstLine(ex.providerMessage()));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("errorCode", ex.errorCode());
        body.put("message", ex.providerMessage());
        body.put("provider", ex.provider());
        body.put("status", ex.status().value());
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.status(ex.status()).body(body);
    }

    private String firstLine(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        int newline = value.indexOf('\n');
        return newline < 0 ? value : value.substring(0, newline);
    }
}
