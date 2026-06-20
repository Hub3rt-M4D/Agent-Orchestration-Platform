package com.flabs.mcp_registry_service.server;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.mcp_registry_service.proxy.ToolsExecutionProxy;
import com.flabs.mcp_registry_service.proxy.VaultProxy;

import feign.FeignException;

@Service
public class UserMcpConnectionService {

    private static final String CONNECTION_SCOPE = "mcp-user-connection";

    private final McpServerRepository serverRepository;
    private final McpToolPolicyRepository policyRepository;
    private final VaultProxy vaultProxy;
    private final ToolsExecutionProxy toolsExecutionProxy;

    public UserMcpConnectionService(
            McpServerRepository serverRepository,
            McpToolPolicyRepository policyRepository,
            VaultProxy vaultProxy,
            ToolsExecutionProxy toolsExecutionProxy) {
        this.serverRepository = serverRepository;
        this.policyRepository = policyRepository;
        this.vaultProxy = vaultProxy;
        this.toolsExecutionProxy = toolsExecutionProxy;
    }

    @Transactional(readOnly = true)
    public List<UserMcpConnectionResponse> findAvailable(UUID userId, String role, String department) {
        Map<String, VaultProxy.SecretResponse> secretsByKey = userConnectionSecrets(userId);
        return serverRepository.findAll(Sort.by("name").ascending()).stream()
                .filter(server -> server.getStatus() == McpServerStatus.ACTIVE)
                .filter(server -> canUseServer(server, userId, role, department))
                .map(server -> {
                    VaultProxy.SecretResponse secret = secretsByKey.get(connectionKey(server.getId(), userId));
                    return UserMcpConnectionResponse.from(server, secret, isServiceConnection(server, role, secret));
                })
                .toList();
    }

    @Transactional
    public UserMcpConnectionResponse upsert(
            UUID userId,
            String role,
            String department,
            UUID serverId,
            UserMcpConnectionRequest request) {
        McpServerEntity server = serverRepository.findById(serverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));
        if (server.getStatus() != McpServerStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "MCP server is not active");
        }
        if (!canUseServer(server, userId, role, department)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "MCP server is not enabled for this user");
        }

        VaultProxy.SecretResponse secret = vaultProxy.upsert(new VaultProxy.SecretRequest(
                connectionKey(serverId, userId),
                request.value().trim(),
                CONNECTION_SCOPE,
                userId,
                trimToNull(request.description())));
        return UserMcpConnectionResponse.from(server, secret, false);
    }

    @Transactional
    public void delete(UUID userId, UUID serverId) {
        serverRepository.findById(serverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));
        vaultProxy.delete(connectionKey(serverId, userId));
    }

    @Transactional(readOnly = true)
    public Object callTool(
            UUID userId,
            String role,
            String department,
            UUID serverId,
            String toolName,
            Map<String, Object> arguments) {
        McpServerEntity server = serverRepository.findById(serverId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));
        if (server.getStatus() != McpServerStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "MCP server is not active");
        }
        if (!canUseServer(server, userId, role, department)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "MCP server is not enabled for this user");
        }
        String token = revealUserToken(serverId, userId);
        if (isGitLabServer(server)) {
            return callGitLabTool(token, toolName, arguments == null ? Map.of() : arguments);
        }
        if (McpStaticToolCatalog.isMicrosoftGraphServer(server)) {
            return callMicrosoftGraphTool(token, toolName, arguments == null ? Map.of() : arguments);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Personal MCP execution is only supported for GitLab and Microsoft Graph tools");
    }

    private Map<String, VaultProxy.SecretResponse> userConnectionSecrets(UUID userId) {
        return vaultProxy.findAll().stream()
                .filter(secret -> CONNECTION_SCOPE.equals(secret.scope()))
                .filter(secret -> userId.equals(secret.ownerUserId()))
                .collect(Collectors.toMap(
                        VaultProxy.SecretResponse::key,
                        Function.identity(),
                        (left, right) -> right));
    }

    private boolean canUseServer(McpServerEntity server, UUID userId, String role, String department) {
        if (isPrivileged(role)) {
            return true;
        }
        List<McpToolPolicyEntity> policies = policyRepository.findByServerId(server.getId(), Sort.unsorted());
        return policies.stream()
                .filter(McpToolPolicyEntity::isEnabled)
                .filter(policy -> matchesPrincipal(policy, userId, role, department))
                .anyMatch(policy -> policy.getPermission() == McpPermission.DISCOVER
                        || policy.getPermission() == McpPermission.EXECUTE);
    }

    private boolean isServiceConnection(McpServerEntity server, String role, VaultProxy.SecretResponse secret) {
        return secret == null && isPrivileged(role)
                && server.getAuthSecretKey() != null && !server.getAuthSecretKey().isBlank();
    }

    private boolean isPrivileged(String role) {
        return "ROLE_ADMIN".equals(role) || "ROLE_IT".equals(role);
    }

    private boolean matchesPrincipal(McpToolPolicyEntity policy, UUID userId, String role, String department) {
        return switch (policy.getPrincipalType()) {
            case USER -> policy.getPrincipalId().equals(userId.toString());
            case ROLE -> policy.getPrincipalId().equals(role);
            case DEPARTMENT -> department != null && policy.getPrincipalId().equals(department);
        };
    }

    private String connectionKey(UUID serverId, UUID userId) {
        return "mcp:" + serverId + ":user:" + userId;
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String revealUserToken(UUID serverId, UUID userId) {
        String key = connectionKey(serverId, userId);
        try {
            VaultProxy.SecretValue secret = vaultProxy.reveal(key);
            if (secret == null || secret.value() == null || secret.value().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "MCP account token is empty");
            }
            return secret.value();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No personal MCP account is configured for this user");
        }
    }

    private boolean isGitLabServer(McpServerEntity server) {
        String name = server.getName() == null ? "" : server.getName();
        String url = server.getUrl() == null ? "" : server.getUrl();
        return name.equalsIgnoreCase("GitLab") || url.toLowerCase().contains("gitlab");
    }

    private Object callMicrosoftGraphTool(String token, String toolName, Map<String, Object> arguments) {
        if (!McpStaticToolCatalog.isMicrosoftGraphTool(toolName)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unsupported personal Microsoft Graph MCP tool: " + toolName);
        }
        try {
            return toolsExecutionProxy.executeTool(toolName, token, arguments);
        } catch (FeignException e) {
            return toolError("Microsoft Graph tool call failed", toolName, e);
        }
    }

    private Object callGitLabTool(String token, String toolName, Map<String, Object> arguments) {
        try {
            return switch (toolName) {
                case "search_repositories" -> toolsExecutionProxy.listGitLabProjects(
                        token,
                        stringArg(arguments, "search", "query", "name"),
                        intArg(arguments, 50, "limit", "per_page"));
                case "get_file_contents" -> {
                    String ref = stringArg(arguments, "ref", "branch", "branchName");
                    yield toolsExecutionProxy.getGitLabFile(
                            token,
                            longArg(arguments, "project_id", "projectId", "id"),
                            requiredStringArg(arguments, "file_path", "filePath", "path"),
                            ref == null ? "main" : ref);
                }
                case "create_branch" -> toolsExecutionProxy.createGitLabBranch(
                        token,
                        longArg(arguments, "project_id", "projectId", "id"),
                        new ToolsExecutionProxy.GitLabBranchRequest(
                                requiredStringArg(arguments, "branch", "name", "branchName"),
                                requiredStringArg(arguments, "ref")));
                case "create_or_update_file" -> createOrUpdateGitLabFile(token, arguments);
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Unsupported personal GitLab MCP tool: " + toolName);
            };
        } catch (FeignException e) {
            return toolError("GitLab tool call failed", toolName, e);
        }
    }

    private Object createOrUpdateGitLabFile(String token, Map<String, Object> arguments) {
        Long projectId = longArg(arguments, "project_id", "projectId", "id");
        String branchName = stringArg(arguments, "branch", "branchName");
        ToolsExecutionProxy.GitLabFileRequest request = new ToolsExecutionProxy.GitLabFileRequest(
                requiredStringArg(arguments, "file_path", "filePath", "path"),
                requiredStringArg(arguments, "content"),
                requiredStringArg(arguments, "commit_message", "commitMessage"),
                branchName == null ? "main" : branchName);
        try {
            return toolsExecutionProxy.updateGitLabFile(token, projectId, request);
        } catch (FeignException.NotFound e) {
            return toolsExecutionProxy.createGitLabFile(token, projectId, request);
        }
    }

    private Map<String, Object> toolError(String errorMessage, String toolName, FeignException error) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("error", errorMessage);
        result.put("tool", toolName);
        result.put("status", error.status());
        result.put("message", error.getMessage());
        return result;
    }

    private String requiredStringArg(Map<String, Object> arguments, String... keys) {
        String value = stringArg(arguments, keys);
        if (value == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Missing required argument: " + String.join("/", keys));
        }
        return value;
    }

    private String stringArg(Map<String, Object> arguments, String... keys) {
        for (String key : keys) {
            Object value = arguments.get(key);
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value).trim();
            }
        }
        return null;
    }

    private Long longArg(Map<String, Object> arguments, String... keys) {
        String value = requiredStringArg(arguments, keys);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Argument must be numeric: " + String.join("/", keys));
        }
    }

    private int intArg(Map<String, Object> arguments, int fallback, String... keys) {
        String value = stringArg(arguments, keys);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
