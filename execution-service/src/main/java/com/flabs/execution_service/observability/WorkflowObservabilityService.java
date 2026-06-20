package com.flabs.execution_service.observability;

import static com.flabs.execution_service.observability.WorkflowObservabilityModels.AgentObservabilityRow;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.ErrorCount;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.ExecutionObservabilityDetail;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.MetricValue;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.NodeMetric;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.ObservabilityLink;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.ObservabilitySummary;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.StatusCount;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.TimelineEvent;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.ToolObservabilityRow;
import static com.flabs.execution_service.observability.WorkflowObservabilityModels.WorkflowObservabilityRow;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.history.WorkflowExecutionEntity;
import com.flabs.execution_service.history.WorkflowExecutionRepository;
import com.flabs.execution_service.history.WorkflowExecutionStatus;
import com.flabs.execution_service.model.WorkflowExecutionResult;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionEnvelope;
import com.flabs.execution_service.model.WorkflowExecutionResult.NodeExecutionStep;
import com.flabs.execution_service.model.WorkflowExecutionResult.SecurityEvent;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;

@Service
@Transactional(readOnly = true)
public class WorkflowObservabilityService {

    private static final int DEFAULT_LIMIT = 500;
    private static final String UNKNOWN = "unknown";

    private final WorkflowExecutionRepository repository;
    private final ObjectMapper objectMapper;
    private final String grafanaBaseUrl;

    public WorkflowObservabilityService(
            WorkflowExecutionRepository repository,
            ObjectMapper objectMapper,
            @Value("${observability.grafana.base-url:http://localhost:3000}") String grafanaBaseUrl) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.grafanaBaseUrl = stripTrailingSlash(grafanaBaseUrl);
    }

    public ObservabilitySummary summary(int limit) {
        List<ExecutionRecord> records = loadRecords(limit);
        long total = records.size();
        long completed = count(records, WorkflowExecutionStatus.COMPLETED);
        long failed = count(records, WorkflowExecutionStatus.FAILED);
        long running = count(records, WorkflowExecutionStatus.RUNNING);
        long waiting = count(records, WorkflowExecutionStatus.WAITING_HUMAN);
        Instant since = Instant.now().minus(Duration.ofHours(24));

        EnumMap<WorkflowExecutionStatus, Long> statusCounts = new EnumMap<>(WorkflowExecutionStatus.class);
        for (WorkflowExecutionStatus status : WorkflowExecutionStatus.values()) {
            statusCounts.put(status, count(records, status));
        }

        Map<String, Long> errors = records.stream()
                .filter(record -> record.entity.getStatus() == WorkflowExecutionStatus.FAILED)
                .map(record -> errorType(record.entity.getErrorMessage()))
                .collect(Collectors.groupingBy(value -> value, Collectors.counting()));

        List<Long> durations = durations(records);
        long workflowsAffected = records.stream()
                .map(record -> record.entity.getWorkflowId())
                .filter(Objects::nonNull)
                .distinct()
                .count();
        long usersAffected = records.stream()
                .map(record -> record.entity.getUserId())
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .count();
        long securityEvents = records.stream()
                .mapToLong(record -> record.result.getSecurityEvents().size())
                .sum();
        long emptyOutputs = records.stream()
                .filter(record -> isBlank(record.entity.getFinalOutput()))
                .count();

        return new ObservabilitySummary(
                total,
                running,
                completed,
                failed,
                waiting,
                percentage(completed, total),
                percentage(failed, total),
                average(durations),
                percentile(durations, 0.95),
                percentile(durations, 0.99),
                records.stream()
                        .filter(record -> record.entity.getStartedAt() != null && !record.entity.getStartedAt().isBefore(since))
                        .count(),
                workflowsAffected,
                usersAffected,
                securityEvents,
                emptyOutputs,
                statusCounts.entrySet().stream()
                        .map(entry -> new StatusCount(entry.getKey(), entry.getValue()))
                        .toList(),
                errors.entrySet().stream()
                        .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                        .limit(5)
                        .map(entry -> new ErrorCount(entry.getKey(), entry.getValue()))
                        .toList(),
                platformSignals(records),
                globalLinks());
    }

    public List<WorkflowObservabilityRow> workflows(int limit) {
        return loadRecords(limit).stream()
                .filter(record -> record.entity.getWorkflowId() != null)
                .collect(Collectors.groupingBy(record -> record.entity.getWorkflowId()))
                .values()
                .stream()
                .map(this::workflowRow)
                .sorted(Comparator.comparing(
                        WorkflowObservabilityRow::latestStartedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public List<AgentObservabilityRow> agents(int limit) {
        Map<String, AgentStats> stats = new LinkedHashMap<>();
        for (ExecutionRecord record : loadRecords(limit)) {
            List<CompiledNode> nodes = record.compiledWorkflow == null
                    ? List.of()
                    : record.compiledWorkflow.nodes();
            Set<String> executedNodeIds = executedNodeIds(nodes, record.result);
            long nodeDuration = estimatedNodeDuration(record.entity.getDurationMs(), Math.max(1, executedNodeIds.size()));

            for (CompiledNode node : nodes) {
                if (!isLlmAgentNode(node) || !executedNodeIds.contains(node.id().toString())) {
                    continue;
                }
                String nodeType = nodeType(node);
                String agentType = agentType(node);
                String model = model(node);
                String key = String.join("|", nodeType, agentType, model);
                AgentStats stat = stats.computeIfAbsent(key, ignored -> new AgentStats(nodeType, agentType, model));
                stat.invocations++;
                stat.durations.add(nodeDuration);
                if (record.entity.getStatus() == WorkflowExecutionStatus.FAILED) {
                    stat.failedExecutions++;
                } else {
                    stat.successfulExecutions++;
                }
                if (isBlank(record.entity.getFinalOutput())) {
                    stat.emptyResponses++;
                }
                stat.securityEvents += securityEventsForNode(record.result, node.id().toString());
                stat.toolCalls += toolCallCount(node);
            }
        }
        return stats.values().stream()
                .map(AgentStats::toRow)
                .sorted(Comparator.comparing(AgentObservabilityRow::invocations).reversed())
                .toList();
    }

    public List<ToolObservabilityRow> tools(int limit) {
        Map<String, ToolStats> stats = new LinkedHashMap<>();
        for (ExecutionRecord record : loadRecords(limit)) {
            List<CompiledNode> nodes = record.compiledWorkflow == null
                    ? List.of()
                    : record.compiledWorkflow.nodes();
            Set<String> executedNodeIds = executedNodeIds(nodes, record.result);
            long nodeDuration = estimatedNodeDuration(record.entity.getDurationMs(), Math.max(1, executedNodeIds.size()));

            for (CompiledNode node : nodes) {
                if (!executedNodeIds.contains(node.id().toString()) || !isToolLike(node)) {
                    continue;
                }
                for (ToolIdentity identity : toolIdentities(node)) {
                    String key = String.join("|", identity.toolType, identity.toolName, identity.application);
                    ToolStats stat = stats.computeIfAbsent(
                            key,
                            ignored -> new ToolStats(identity.toolType, identity.toolName, identity.application));
                    stat.calls++;
                    stat.durations.add(nodeDuration);
                    stat.workflowIds.add(record.entity.getWorkflowId());
                    stat.agentNodeIds.add(node.id().toString());
                    if (record.entity.getStatus() == WorkflowExecutionStatus.FAILED) {
                        stat.failedCalls++;
                        stat.latestError = firstNonBlank(record.entity.getErrorMessage(), stat.latestError);
                    } else {
                        stat.successfulCalls++;
                    }
                }
            }
        }
        return stats.values().stream()
                .map(ToolStats::toRow)
                .sorted(Comparator.comparing(ToolObservabilityRow::calls).reversed())
                .toList();
    }

    public ExecutionObservabilityDetail executionDetail(UUID executionId) {
        WorkflowExecutionEntity entity = repository.findById(executionId)
                .orElseThrow(() -> new IllegalArgumentException("Execution not found: " + executionId));
        ExecutionRecord record = new ExecutionRecord(entity, readResult(entity.getResultJson()), readCompiled(entity.getCompiledWorkflowJson()));
        List<NodeMetric> nodeMetrics = nodeMetrics(record);
        return new ExecutionObservabilityDetail(
                entity.getId(),
                entity.getWorkflowId(),
                entity.getWorkflowName(),
                entity.getWorkflowVersion(),
                entity.getCompiledWorkflowId() == null ? null : entity.getCompiledWorkflowId().toString(),
                entity.getSourceHash(),
                entity.getUserId(),
                entity.getSessionId(),
                entity.getStatus(),
                entity.getStartedAt(),
                entity.getEndedAt(),
                entity.getDurationMs(),
                preview(entity.getFinalOutput()),
                entity.getErrorMessage(),
                timeline(record, nodeMetrics),
                nodeMetrics,
                record.result.getSecurityEvents(),
                executionMetrics(record, nodeMetrics),
                executionLinks(entity),
                readObject(entity.getCompiledWorkflowJson()));
    }

    private List<ExecutionRecord> loadRecords(int requestedLimit) {
        int limit = requestedLimit <= 0 ? DEFAULT_LIMIT : Math.min(requestedLimit, 5_000);
        return repository.findAllByOrderByStartedAtDesc(PageRequest.of(0, limit)).stream()
                .map(entity -> new ExecutionRecord(
                        entity,
                        readResult(entity.getResultJson()),
                        readCompiled(entity.getCompiledWorkflowJson())))
                .toList();
    }

    private WorkflowObservabilityRow workflowRow(List<ExecutionRecord> records) {
        ExecutionRecord latest = records.stream()
                .max(Comparator.comparing(
                        record -> record.entity.getStartedAt(),
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(records.get(0));
        long total = records.size();
        long completed = count(records, WorkflowExecutionStatus.COMPLETED);
        long failed = count(records, WorkflowExecutionStatus.FAILED);
        long waiting = count(records, WorkflowExecutionStatus.WAITING_HUMAN);
        List<Long> durations = durations(records);
        long usersAffected = records.stream()
                .map(record -> record.entity.getUserId())
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .count();
        long securityEvents = records.stream()
                .mapToLong(record -> record.result.getSecurityEvents().size())
                .sum();

        return new WorkflowObservabilityRow(
                latest.entity.getWorkflowId(),
                latest.entity.getWorkflowName(),
                latest.entity.getWorkflowVersion() == null ? 0 : latest.entity.getWorkflowVersion(),
                total,
                completed,
                failed,
                waiting,
                percentage(completed, total),
                percentage(failed, total),
                average(durations),
                percentile(durations, 0.95),
                percentile(durations, 0.99),
                latest.entity.getStartedAt(),
                latest.entity.getStatus(),
                usersAffected,
                securityEvents,
                latest.entity.getErrorMessage());
    }

    private List<NodeMetric> nodeMetrics(ExecutionRecord record) {
        List<CompiledNode> nodes = record.compiledWorkflow == null
                ? List.of()
                : record.compiledWorkflow.nodes();
        Set<String> executedNodeIds = executedNodeIds(nodes, record.result);
        long nodeDuration = estimatedNodeDuration(record.entity.getDurationMs(), Math.max(1, executedNodeIds.size()));

        return nodes.stream()
                .map(node -> {
                    String nodeId = node.id().toString();
                    List<NodeExecutionStep> steps = matchingSteps(record.result, node);
                    List<NodeExecutionEnvelope> envelopes = matchingEnvelopes(record.result, node);
                    String outputKey = envelopes.stream()
                            .map(NodeExecutionEnvelope::getOutputKey)
                            .filter(value -> !isBlank(value))
                            .findFirst()
                            .orElse(outputKey(node));
                    String outputPreview = envelopes.stream()
                            .map(NodeExecutionEnvelope::getOutput)
                            .filter(Objects::nonNull)
                            .map(String::valueOf)
                            .map(this::preview)
                            .filter(value -> !isBlank(value))
                            .findFirst()
                            .orElseGet(() -> steps.stream()
                                    .map(NodeExecutionStep::getOutput)
                                    .filter(value -> !isBlank(value))
                                    .map(this::preview)
                                    .findFirst()
                                    .orElse(""));
                    boolean executed = executedNodeIds.contains(nodeId);
                    return new NodeMetric(
                            nodeId,
                            node.name(),
                            nodeType(node),
                            agentType(node),
                            model(node),
                            executed ? nodeStatus(record.entity.getStatus()) : "not_run",
                            executed ? nodeDuration : null,
                            outputKey,
                            outputPreview,
                            record.entity.getStatus() == WorkflowExecutionStatus.FAILED && executed
                                    ? errorType(record.entity.getErrorMessage())
                                    : null,
                            steps.size(),
                            envelopes.size(),
                            toolCallCount(node));
                })
                .toList();
    }

    private List<TimelineEvent> timeline(ExecutionRecord record, List<NodeMetric> nodeMetrics) {
        List<TimelineEvent> events = new ArrayList<>();
        WorkflowExecutionEntity entity = record.entity;
        events.add(new TimelineEvent(
                "workflow_started",
                entity.getStartedAt(),
                null,
                "ok",
                "execution-service",
                null,
                entity.getWorkflowName(),
                null,
                null,
                "Ejecucion recibida"));
        if (entity.getCompiledWorkflowId() != null) {
            events.add(new TimelineEvent(
                    "workflow_compiled",
                    entity.getStartedAt(),
                    null,
                    "ok",
                    "compile-service",
                    null,
                    entity.getWorkflowName(),
                    null,
                    null,
                    "Workflow compilado version " + entity.getWorkflowVersion()));
        }
        for (NodeMetric node : nodeMetrics) {
            if ("not_run".equals(node.status())) {
                continue;
            }
            events.add(new TimelineEvent(
                    "node_executed",
                    null,
                    node.durationMs(),
                    node.status(),
                    serviceForNode(node.nodeType()),
                    node.nodeId(),
                    node.nodeName(),
                    node.nodeType(),
                    node.agentType(),
                    node.outputPreview()));
        }
        for (SecurityEvent event : record.result.getSecurityEvents()) {
            events.add(new TimelineEvent(
                    "security_event",
                    parseInstant(event.getTimestamp()).orElse(null),
                    event.getDurationMs(),
                    normalize(event.getStatus()),
                    "ai-firewall",
                    event.getNodeId(),
                    event.getNodeName(),
                    null,
                    null,
                    securityMessage(event)));
        }
        events.add(new TimelineEvent(
                switch (entity.getStatus()) {
                    case COMPLETED -> "workflow_completed";
                    case FAILED -> "workflow_failed";
                    case WAITING_HUMAN -> "workflow_waiting_human";
                    case CANCELLED -> "workflow_cancelled";
                    default -> "workflow_running";
                },
                firstNonNull(entity.getEndedAt(), entity.getStartedAt()),
                entity.getDurationMs(),
                nodeStatus(entity.getStatus()),
                "execution-service",
                null,
                entity.getWorkflowName(),
                null,
                null,
                firstNonBlank(entity.getErrorMessage(), preview(entity.getFinalOutput()))));
        return events;
    }

    private Map<String, Object> executionMetrics(ExecutionRecord record, List<NodeMetric> nodeMetrics) {
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("durationMs", record.entity.getDurationMs());
        metrics.put("stepCount", record.result.getSteps().size());
        metrics.put("envelopeCount", record.result.getEnvelopes().size());
        metrics.put("securityEventCount", record.result.getSecurityEvents().size());
        metrics.put("nodeCount", nodeMetrics.size());
        metrics.put("executedNodeCount", nodeMetrics.stream().filter(node -> !"not_run".equals(node.status())).count());
        metrics.put("toolCallCount", nodeMetrics.stream().mapToInt(NodeMetric::toolCallsCount).sum());
        metrics.put("emptyFinalOutput", isBlank(record.entity.getFinalOutput()));
        metrics.put("waitingForHuman", record.entity.getStatus() == WorkflowExecutionStatus.WAITING_HUMAN);
        metrics.put("failed", record.entity.getStatus() == WorkflowExecutionStatus.FAILED);
        return metrics;
    }

    private List<ObservabilityLink> globalLinks() {
        return List.of(
                new ObservabilityLink("Workflow Telemetry", "grafana", grafanaBaseUrl
                        + "/d/synapse-workflow-telemetry/workflow-telemetry?orgId=1&from=now-1h&to=now&refresh=30s"),
                new ObservabilityLink("Platform Overview", "grafana", grafanaBaseUrl
                        + "/d/platform-overview/platform-overview?orgId=1&from=now-1h&to=now&refresh=30s"),
                new ObservabilityLink("Logs", "loki", exploreUrl("loki", "{service=~\".+\"}")),
                new ObservabilityLink("Traces", "tempo", exploreUrl("tempo", "")));
    }

    private List<ObservabilityLink> executionLinks(WorkflowExecutionEntity entity) {
        String executionId = entity.getId() == null ? "" : entity.getId().toString();
        String workflowId = entity.getWorkflowId() == null ? "" : entity.getWorkflowId().toString();
        return List.of(
                new ObservabilityLink("Logs por ejecucion", "loki", exploreUrl(
                        "loki",
                        "{service=~\"execution-service|compile-service|tools-execution-service|sandbox-lifecicle-service|rag-service|ai-firewall\"} |= \""
                                + executionId + "\"")),
                new ObservabilityLink("Logs por workflow", "loki", exploreUrl(
                        "loki",
                        "{service=~\"execution-service|compile-service|tools-execution-service|sandbox-lifecicle-service|rag-service|ai-firewall\"} |= \""
                                + workflowId + "\"")),
                new ObservabilityLink("Buscar trazas", "tempo", exploreUrl("tempo", "")),
                new ObservabilityLink("Dashboard tecnico", "grafana", grafanaBaseUrl
                        + "/d/synapse-workflow-telemetry/workflow-telemetry?orgId=1&from=now-6h&to=now&refresh=30s"));
    }

    private String exploreUrl(String datasource, String expr) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("datasource", datasource);
        payload.put("queries", List.of(Map.of("refId", "A", "expr", expr, "queryType", "range")));
        payload.put("range", Map.of("from", "now-1h", "to", "now"));
        try {
            return grafanaBaseUrl + "/explore?orgId=1&left="
                    + URLEncoder.encode(objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return grafanaBaseUrl + "/explore";
        }
    }

    private List<MetricValue> platformSignals(List<ExecutionRecord> records) {
        long failed = count(records, WorkflowExecutionStatus.FAILED);
        long waiting = count(records, WorkflowExecutionStatus.WAITING_HUMAN);
        long running = count(records, WorkflowExecutionStatus.RUNNING);
        return List.of(
                new MetricValue("Failure rate", percentage(failed, records.size()), "%", failed > 0 ? "attention" : "stable"),
                new MetricValue("Waiting human", waiting, "executions", waiting > 0 ? "attention" : "stable"),
                new MetricValue("Running now", running, "executions", running > 0 ? "active" : "stable"));
    }

    private Set<String> executedNodeIds(List<CompiledNode> nodes, WorkflowExecutionResult result) {
        Set<String> ids = new LinkedHashSet<>();
        for (CompiledNode node : nodes) {
            if (!matchingSteps(result, node).isEmpty() || !matchingEnvelopes(result, node).isEmpty()) {
                ids.add(node.id().toString());
            }
        }
        return ids;
    }

    private List<NodeExecutionStep> matchingSteps(WorkflowExecutionResult result, CompiledNode node) {
        if (result == null || node == null) {
            return List.of();
        }
        return result.getSteps().stream()
                .filter(step -> matchesNode(step.getAuthor(), node) || matchesNode(step.getNodeName(), node))
                .toList();
    }

    private List<NodeExecutionEnvelope> matchingEnvelopes(WorkflowExecutionResult result, CompiledNode node) {
        if (result == null || node == null) {
            return List.of();
        }
        return result.getEnvelopes().stream()
                .filter(envelope -> matchesNode(envelope.getNodeId(), node) || matchesNode(envelope.getNodeName(), node))
                .toList();
    }

    private boolean matchesNode(String value, CompiledNode node) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String nodeId = node.id().toString();
        return value.equals(nodeId) || value.endsWith(nodeId) || value.equals(node.name());
    }

    private long securityEventsForNode(WorkflowExecutionResult result, String nodeId) {
        return result.getSecurityEvents().stream()
                .filter(event -> nodeId.equals(event.getNodeId()))
                .count();
    }

    private boolean isToolLike(CompiledNode node) {
        return switch (node.type()) {
            case TOOL_NODE, INTERNAL_TOOL_NODE, CODE_NODE, RAG_NODE -> true;
            default -> false;
        };
    }

    private List<ToolIdentity> toolIdentities(CompiledNode node) {
        if (node == null || node.type() == null) {
            return List.of(new ToolIdentity(UNKNOWN, UNKNOWN, UNKNOWN));
        }
        return switch (node.type()) {
            case INTERNAL_TOOL_NODE -> List.of(new ToolIdentity(
                    "internal_tool",
                    specString(node, "toolName", node.name()),
                    specString(node, "application", "internal")));
            case TOOL_NODE -> toolNamesByServer(node).isEmpty()
                    ? List.of(new ToolIdentity("mcp", node.name(), "mcp"))
                    : toolNamesByServer(node).stream()
                            .map(tool -> new ToolIdentity("mcp", tool, "mcp"))
                            .toList();
            case CODE_NODE -> List.of(new ToolIdentity("sandbox", specString(node, "language", "code"), "sandbox"));
            case RAG_NODE -> List.of(new ToolIdentity("rag", "retrieve", "rag-service"));
            default -> List.of(new ToolIdentity(node.type().name().toLowerCase(Locale.ROOT), node.name(), UNKNOWN));
        };
    }

    @SuppressWarnings("unchecked")
    private List<String> toolNamesByServer(CompiledNode node) {
        Object value = node.spec().get("toolNamesByServer");
        if (!(value instanceof Map<?, ?> map)) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        map.values().forEach(item -> {
            if (item instanceof List<?> list) {
                list.stream()
                        .map(String::valueOf)
                        .filter(text -> !text.isBlank())
                        .forEach(names::add);
            } else if (item instanceof String text && !text.isBlank()) {
                names.add(text);
            } else if (item instanceof Map<?, ?> nested) {
                ((Map<String, Object>) nested).values().stream()
                        .map(String::valueOf)
                        .filter(text -> !text.isBlank())
                        .forEach(names::add);
            }
        });
        return names;
    }

    private int toolCallCount(CompiledNode node) {
        if (node == null || node.type() == null) {
            return 0;
        }
        return switch (node.type()) {
            case TOOL_NODE -> Math.max(1, toolNamesByServer(node).size());
            case INTERNAL_TOOL_NODE, CODE_NODE, RAG_NODE -> 1;
            default -> 0;
        };
    }

    private boolean isLlmAgentNode(CompiledNode node) {
        return node != null && node.type() == CompiledNodeType.AI_NODE;
    }

    private String model(CompiledNode node) {
        return specString(node, "model", UNKNOWN);
    }

    private String outputKey(CompiledNode node) {
        return specString(node, "outputKey", "");
    }

    private String specString(CompiledNode node, String key, String fallback) {
        Object value = node.spec().get(key);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        return fallback;
    }

    private String nodeType(CompiledNode node) {
        return node.type() == null ? UNKNOWN : node.type().name();
    }

    private String agentType(CompiledNode node) {
        if (node == null || node.type() == null) {
            return UNKNOWN;
        }
        return switch (node.type()) {
            case AI_NODE -> "llm";
            case TOOL_NODE, INTERNAL_TOOL_NODE -> "tool";
            case CODE_NODE -> "sandbox";
            case RAG_NODE -> "rag";
            case HUMAN_IN_THE_LOOP_NODE -> "human";
            case DECISION_NODE -> "decision";
            case TRANSFORMATION_NODE -> "transformation";
            case TRIGGER_NODE -> "trigger";
            case PARALLEL_EXECUTION_NODE -> "parallel";
            case WORKFLOWAGENT_NODE -> "workflow_agent";
        };
    }

    private String serviceForNode(String nodeType) {
        return switch (normalize(nodeType)) {
            case "CODE_NODE" -> "tools-execution-service";
            case "RAG_NODE" -> "rag-service";
            case "TOOL_NODE", "INTERNAL_TOOL_NODE" -> "tools-execution-service";
            default -> "execution-service";
        };
    }

    private long estimatedNodeDuration(Long workflowDurationMs, int executedNodes) {
        if (workflowDurationMs == null || workflowDurationMs <= 0) {
            return 0;
        }
        return Math.max(1, workflowDurationMs / Math.max(1, executedNodes));
    }

    private String nodeStatus(WorkflowExecutionStatus status) {
        if (status == null) {
            return UNKNOWN;
        }
        return switch (status) {
            case COMPLETED -> "completed";
            case FAILED -> "failed";
            case WAITING_HUMAN -> "waiting_human";
            case CANCELLED -> "cancelled";
            case RUNNING -> "running";
        };
    }

    private String securityMessage(SecurityEvent event) {
        String decision = firstNonBlank(event.getDecision(), "decision");
        String severity = firstNonBlank(event.getSeverity(), "severity");
        String reason = event.getReasons().isEmpty() ? "" : ": " + String.join(", ", event.getReasons());
        return decision + " / " + severity + reason;
    }

    private WorkflowExecutionResult readResult(String json) {
        if (isBlank(json)) {
            return new WorkflowExecutionResult();
        }
        try {
            return objectMapper.readValue(json, WorkflowExecutionResult.class);
        } catch (Exception e) {
            return new WorkflowExecutionResult();
        }
    }

    private CompiledWorkflow readCompiled(String json) {
        if (isBlank(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, CompiledWorkflow.class);
        } catch (Exception e) {
            return null;
        }
    }

    private Object readObject(String json) {
        if (isBlank(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return null;
        }
    }

    private long count(List<ExecutionRecord> records, WorkflowExecutionStatus status) {
        return records.stream()
                .filter(record -> record.entity.getStatus() == status)
                .count();
    }

    private List<Long> durations(List<ExecutionRecord> records) {
        return records.stream()
                .map(record -> record.entity.getDurationMs())
                .filter(value -> value != null && value >= 0)
                .sorted()
                .toList();
    }

    private double average(List<Long> values) {
        return values.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    private double percentile(List<Long> sortedValues, double percentile) {
        if (sortedValues.isEmpty()) {
            return 0;
        }
        int index = (int) Math.ceil(percentile * sortedValues.size()) - 1;
        return sortedValues.get(Math.max(0, Math.min(index, sortedValues.size() - 1)));
    }

    private double percentage(long part, long total) {
        if (total <= 0) {
            return 0;
        }
        return Math.round((part * 10000.0) / total) / 100.0;
    }

    private String errorType(String errorMessage) {
        if (isBlank(errorMessage)) {
            return UNKNOWN;
        }
        String text = errorMessage.trim();
        int separator = text.indexOf(':');
        if (separator > 0 && separator < 80) {
            return text.substring(0, separator);
        }
        return text.length() > 80 ? text.substring(0, 80) : text;
    }

    private String preview(String value) {
        if (isBlank(value)) {
            return "";
        }
        String normalized = value.replaceAll("\\s+", " ").trim();
        return normalized.length() > 240 ? normalized.substring(0, 240) + "..." : normalized;
    }

    private Optional<Instant> parseInstant(String value) {
        if (isBlank(value)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Instant.parse(value));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String normalize(String value) {
        return value == null ? UNKNOWN : value;
    }

    private String firstNonBlank(String first, String second) {
        return isBlank(first) ? second : first;
    }

    private <T> T firstNonNull(T first, T second) {
        return first != null ? first : second;
    }

    private String stripTrailingSlash(String value) {
        if (value == null || value.isBlank()) {
            return "http://localhost:3000";
        }
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private record ExecutionRecord(
            WorkflowExecutionEntity entity,
            WorkflowExecutionResult result,
            CompiledWorkflow compiledWorkflow) {
    }

    private record ToolIdentity(
            String toolType,
            String toolName,
            String application) {
    }

    private static final class AgentStats {
        private final String nodeType;
        private final String agentType;
        private final String model;
        private final List<Long> durations = new ArrayList<>();
        private long invocations;
        private long successfulExecutions;
        private long failedExecutions;
        private long emptyResponses;
        private long securityEvents;
        private long toolCalls;

        private AgentStats(String nodeType, String agentType, String model) {
            this.nodeType = nodeType;
            this.agentType = agentType;
            this.model = model;
        }

        private AgentObservabilityRow toRow() {
            List<Long> sortedDurations = durations.stream().sorted().toList();
            return new AgentObservabilityRow(
                    nodeType,
                    agentType,
                    model,
                    invocations,
                    successfulExecutions,
                    failedExecutions,
                    sortedDurations.stream().mapToLong(Long::longValue).average().orElse(0),
                    percentile(sortedDurations, 0.95),
                    percentile(sortedDurations, 0.99),
                    emptyResponses,
                    securityEvents,
                    toolCalls);
        }

        private double percentile(List<Long> sortedValues, double percentile) {
            if (sortedValues.isEmpty()) {
                return 0;
            }
            int index = (int) Math.ceil(percentile * sortedValues.size()) - 1;
            return sortedValues.get(Math.max(0, Math.min(index, sortedValues.size() - 1)));
        }
    }

    private static final class ToolStats {
        private final String toolType;
        private final String toolName;
        private final String application;
        private final List<Long> durations = new ArrayList<>();
        private final Set<UUID> workflowIds = new LinkedHashSet<>();
        private final Set<String> agentNodeIds = new LinkedHashSet<>();
        private long calls;
        private long successfulCalls;
        private long failedCalls;
        private String latestError;

        private ToolStats(String toolType, String toolName, String application) {
            this.toolType = toolType;
            this.toolName = toolName;
            this.application = application;
        }

        private ToolObservabilityRow toRow() {
            List<Long> sortedDurations = durations.stream().sorted().toList();
            return new ToolObservabilityRow(
                    toolType,
                    toolName,
                    application,
                    calls,
                    successfulCalls,
                    failedCalls,
                    sortedDurations.stream().mapToLong(Long::longValue).average().orElse(0),
                    percentile(sortedDurations, 0.95),
                    workflowIds.stream().filter(Objects::nonNull).count(),
                    agentNodeIds.size(),
                    latestError);
        }

        private double percentile(List<Long> sortedValues, double percentile) {
            if (sortedValues.isEmpty()) {
                return 0;
            }
            int index = (int) Math.ceil(percentile * sortedValues.size()) - 1;
            return sortedValues.get(Math.max(0, Math.min(index, sortedValues.size() - 1)));
        }
    }
}
