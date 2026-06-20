package com.flabs.mcp_registry_service.server;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.mcp_registry_service.proxy.VaultProxy;
import com.google.adk.tools.mcp.McpSessionManager;
import com.google.adk.tools.mcp.SseServerParameters;
import com.google.adk.tools.mcp.StdioConnectionParameters;
import com.google.adk.tools.mcp.StdioServerParameters;
import com.google.adk.tools.mcp.StreamableHttpServerParameters;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;

@Service
public class McpDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(McpDiscoveryService.class);

    private final McpServerRepository repository;
    private final VaultProxy vaultProxy;
    private final ConcurrentHashMap<UUID, McpSyncClient> sessionCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Object> sessionLocks = new ConcurrentHashMap<>();

    public McpDiscoveryService(McpServerRepository repository, VaultProxy vaultProxy) {
        this.repository = repository;
        this.vaultProxy = vaultProxy;
    }

    private McpSyncClient getOrCreateSession(McpServerEntity server) {
        if (server.getTransportType() == TransportType.STREAMABLE_HTTP) {
            log.debug("Creating temporary MCP session for server '{}' (StreamableHTTP)", server.getName());
            return createStreamableHttpClient(server);
        }
        Object lock = sessionLocks.computeIfAbsent(server.getId(), k -> new Object());
        synchronized (lock) {
            McpSyncClient existing = sessionCache.get(server.getId());
            if (existing != null) {
                return existing;
            }
            log.debug("Creating new MCP session for server '{}' ({})", server.getName(), server.getTransportType());
            Object params = buildConnectionParams(server);
            McpSyncClient session = McpSessionManager.initializeSession(params);
            sessionCache.put(server.getId(), session);
            return session;
        }
    }

    private McpSyncClient createStreamableHttpClient(McpServerEntity server) {
        StreamableHttpServerParameters.Builder builder = StreamableHttpServerParameters.builder()
                .url(server.getUrl());
        if (hasAuth(server)) {
            String token = resolveSecret(server.getAuthSecretKey());
            builder.headers(Map.of(server.getAuthHeaderName(), headerValue(server.getAuthHeaderName(), token)));
        }
        return McpSessionManager.initializeSession(builder.build());
    }

    private void evictSession(UUID serverId) {
        McpSyncClient session = sessionCache.remove(serverId);
        if (session != null) {
            try {
                session.close();
            } catch (Exception e) {
                log.debug("Failed to close MCP session '{}': {}", serverId, e.getMessage());
            }
        }
    }

    private void closeTemporarySession(McpServerEntity server, McpSyncClient session) {
        if (session == null || server.getTransportType() != TransportType.STREAMABLE_HTTP) {
            return;
        }
        try {
            session.closeGracefully();
            session.close();
        } catch (Exception e) {
            log.debug("Failed to close temporary MCP session '{}': {}", server.getId(), e.getMessage());
        }
    }

    public List<McpToolResponse> discoverTools(UUID serverId) {
        McpServerEntity server = repository.findById(serverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));

        if (server.getStatus() != McpServerStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "MCP server '" + server.getName() + "' is not active");
        }

        log.debug("Discovering tools on MCP server '{}' ({})", server.getName(), server.getTransportType());

        if (McpStaticToolCatalog.isMicrosoftGraphServer(server)) {
            List<McpToolResponse> tools = McpStaticToolCatalog.microsoftGraphTools();
            log.info("Herramientas cargadas desde catalogo local server='{}' toolCount={}",
                    server.getName(), tools.size());
            return tools;
        }

        McpSyncClient session = null;
        try {
            session = getOrCreateSession(server);
            McpSchema.ListToolsResult result = session.listTools();
            List<McpToolResponse> tools = result.tools().stream()
                    .map(McpToolResponse::fromMcpTool)
                    .toList();
            log.info("Herramientas descubiertas server='{}' transport={} toolCount={}",
                    server.getName(), server.getTransportType(), tools.size());
            return tools;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            evictSession(serverId);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Failed to connect to MCP server '" + server.getName() + "': " + e.getMessage());
        } finally {
            closeTemporarySession(server, session);
        }
    }

    public Object callTool(UUID serverId, String toolName, Map<String, Object> arguments) {
        McpServerEntity server = repository.findById(serverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));

        if (server.getStatus() != McpServerStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "MCP server '" + server.getName() + "' is not active");
        }

        log.debug("Calling tool '{}' on MCP server '{}' ({})", toolName, server.getName(), server.getTransportType());

        long start = System.currentTimeMillis();
        McpSyncClient session = null;
        try {
            session = getOrCreateSession(server);
            McpSchema.CallToolResult result = session.callTool(
                    new McpSchema.CallToolRequest(toolName, arguments));

            if (Boolean.TRUE.equals(result.isError())) {
                String errorText = result.content().stream()
                        .filter(c -> c instanceof McpSchema.TextContent)
                        .map(c -> ((McpSchema.TextContent) c).text())
                        .findFirst().orElse("Tool returned an error");
                log.warn("Herramienta retorno error server='{}' tool='{}' error='{}' durationMs={}",
                        server.getName(), toolName, errorText, System.currentTimeMillis() - start);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, errorText);
            }

            log.info("Herramienta ejecutada server='{}' tool='{}' args={} durationMs={}",
                    server.getName(), toolName, arguments == null ? 0 : arguments.size(),
                    System.currentTimeMillis() - start);

            if (result.structuredContent() != null) {
                return result.structuredContent();
            }
            List<String> texts = result.content().stream()
                    .filter(c -> c instanceof McpSchema.TextContent)
                    .map(c -> ((McpSchema.TextContent) c).text())
                    .toList();
            if (texts.size() == 1) {
                return Map.of("text", texts.get(0));
            }
            return texts;

        } catch (ResponseStatusException e) {
            throw e;
        } catch (McpError e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, mcpErrorMessage(e));
        } catch (Exception e) {
            evictSession(serverId);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Failed to call tool '" + toolName + "' on server '" + server.getName() + "': " + e.getMessage());
        } finally {
            closeTemporarySession(server, session);
        }
    }

    private String mcpErrorMessage(McpError error) {
        if (error.getJsonRpcError() != null && error.getJsonRpcError().message() != null
                && !error.getJsonRpcError().message().isBlank()) {
            return error.getJsonRpcError().message();
        }
        String message = error.getMessage();
        return message == null || message.isBlank() ? "MCP tool returned an error" : message;
    }

    private Object buildConnectionParams(McpServerEntity server) {
        if (server.getTransportType() == TransportType.SSE) {
            SseServerParameters.Builder builder = SseServerParameters.builder().url(server.getUrl());
            if (hasAuth(server)) {
                String token = resolveSecret(server.getAuthSecretKey());
                builder.headers(Map.of(server.getAuthHeaderName(), headerValue(server.getAuthHeaderName(), token)));
            }
            return builder.build();
        }

        StdioServerParameters.Builder stdioBuilder = StdioServerParameters.builder()
                .command(server.getCommand());
        if (server.getArgs() != null && !server.getArgs().isEmpty()) {
            stdioBuilder.args(server.getArgs());
        }
        return StdioConnectionParameters.builder()
                .serverParams(stdioBuilder.build())
                .build();
    }

    private String resolveSecret(String vaultKey) {
        try {
            return vaultProxy.reveal(vaultKey).value();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to resolve vault secret '" + vaultKey + "': " + e.getMessage());
        }
    }

    private boolean hasAuth(McpServerEntity server) {
        return server.getAuthHeaderName() != null && !server.getAuthHeaderName().isBlank()
                && server.getAuthSecretKey() != null && !server.getAuthSecretKey().isBlank();
    }

    private String headerValue(String headerName, String secretValue) {
        if ("authorization".equalsIgnoreCase(headerName) && !secretValue.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return "Bearer " + secretValue;
        }
        return secretValue;
    }
}
