package com.flabs.execution_service.runtime.executor;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.flabs.execution_service.proxy.ToolsExecutionServiceProxy;

import feign.FeignException;

@Component
public class RemoteToolsExecutor implements ToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(RemoteToolsExecutor.class);

    private final ToolsExecutionServiceProxy toolsProxy;
    private final String gitlabAccessToken;
    private final String microsoftGraphAccessToken;

    public RemoteToolsExecutor(
            ToolsExecutionServiceProxy toolsProxy,
            @Value("${tools-execution.credentials.gitlab-access-token:}")
            String gitlabAccessToken,
            @Value("${tools-execution.credentials.microsoft-graph-access-token:${MICROSOFT_GRAPH_ACCESS_TOKEN:}}")
            String microsoftGraphAccessToken) {
        this.toolsProxy = toolsProxy;
        this.gitlabAccessToken = gitlabAccessToken;
        this.microsoftGraphAccessToken = microsoftGraphAccessToken;
    }

    @Override
    public ToolResult execute(ToolRequest request) throws Exception {
        long start = System.currentTimeMillis();

        log.debug("Executing tool '{}' via tools-execution-service (application={})",
                request.toolName(), request.application());

        try {
            String token = resolveToken(request.application());
            Object result = toolsProxy.executeTool(request.toolName(), token, request.arguments());
            return new ToolResult(true, result, null, elapsed(start), Map.of());
        } catch (Exception e) {
            String message = toolErrorMessage(e);
            log.warn("Tool execution failed tool='{}' application='{}': {}",
                    request.toolName(), request.application(), message);
            return new ToolResult(false, null, message, elapsed(start), Map.of());
        }
    }

    private String resolveToken(String application) {
        String normalized = application == null ? "" : application.trim().toUpperCase().replace('-', '_');
        return switch (normalized) {
            case "GITLAB" -> normalizedToken(gitlabAccessToken);
            case "MICROSOFT_GRAPH" -> normalizedToken(microsoftGraphAccessToken);
            default -> throw new IllegalArgumentException("Unsupported tool application: " + application);
        };
    }

    private String normalizedToken(String token) {
        return token == null || token.isBlank() ? null : token.trim();
    }

    private long elapsed(long start) {
        return System.currentTimeMillis() - start;
    }

    private String toolErrorMessage(Exception error) {
        if (error instanceof FeignException feignException) {
            String body = feignException.contentUTF8();
            if (body != null && !body.isBlank()) {
                return "[" + feignException.status() + "] " + body;
            }
        }
        return error.getMessage();
    }
}
