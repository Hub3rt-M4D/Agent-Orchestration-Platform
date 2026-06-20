package com.flabs.execution_service.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class WorkflowExecutionResult {

    private UUID executionId;
    private UUID workflowId;
    private List<NodeExecutionStep> steps;
    private List<NodeExecutionEnvelope> envelopes;
    private List<SecurityEvent> securityEvents;
    private String finalOutput;

    public WorkflowExecutionResult() {
        this.steps = List.of();
        this.envelopes = List.of();
        this.securityEvents = List.of();
    }

    public WorkflowExecutionResult(UUID workflowId, List<NodeExecutionStep> steps, String finalOutput) {
        this(workflowId, steps, List.of(), finalOutput);
    }

    public WorkflowExecutionResult(
            UUID workflowId,
            List<NodeExecutionStep> steps,
            List<NodeExecutionEnvelope> envelopes,
            String finalOutput) {
        this(workflowId, steps, envelopes, finalOutput, List.of());
    }

    public WorkflowExecutionResult(
            UUID workflowId,
            List<NodeExecutionStep> steps,
            List<NodeExecutionEnvelope> envelopes,
            String finalOutput,
            List<SecurityEvent> securityEvents) {
        this.workflowId = workflowId;
        this.steps = steps == null ? List.of() : List.copyOf(steps);
        this.envelopes = envelopes == null ? List.of() : List.copyOf(envelopes);
        this.securityEvents = securityEvents == null ? List.of() : List.copyOf(securityEvents);
        this.finalOutput = finalOutput;
    }

    public UUID getExecutionId() { return executionId; }
    public void setExecutionId(UUID executionId) { this.executionId = executionId; }

    public UUID getWorkflowId() { return workflowId; }
    public void setWorkflowId(UUID workflowId) { this.workflowId = workflowId; }

    public List<NodeExecutionStep> getSteps() { return steps; }
    public void setSteps(List<NodeExecutionStep> steps) { this.steps = steps == null ? List.of() : List.copyOf(steps); }

    public List<NodeExecutionEnvelope> getEnvelopes() { return envelopes; }
    public void setEnvelopes(List<NodeExecutionEnvelope> envelopes) { this.envelopes = envelopes == null ? List.of() : List.copyOf(envelopes); }

    public List<SecurityEvent> getSecurityEvents() { return securityEvents; }
    public void setSecurityEvents(List<SecurityEvent> securityEvents) { this.securityEvents = securityEvents == null ? List.of() : List.copyOf(securityEvents); }

    public String getFinalOutput() { return finalOutput; }
    public void setFinalOutput(String finalOutput) { this.finalOutput = finalOutput; }

    public static class SecurityEvent {
        private String id;
        private String caseId;
        private String stage;
        private String operation;
        private String status;
        private String decision;
        private String severity;
        private int riskScore;
        private String nodeId;
        private String nodeName;
        private List<String> reasons;
        private List<String> matchedRules;
        private List<String> suggestedActions;
        private List<Map<String, Object>> findings;
        private Map<String, Object> judge;
        private long durationMs;
        private String timestamp;

        public SecurityEvent() {
            this.reasons = List.of();
            this.matchedRules = List.of();
            this.suggestedActions = List.of();
            this.findings = List.of();
            this.judge = Map.of();
        }

        public SecurityEvent(
                String id,
                String caseId,
                String stage,
                String operation,
                String status,
                String decision,
                String severity,
                int riskScore,
                String nodeId,
                String nodeName,
                List<String> reasons,
                List<String> matchedRules,
                List<String> suggestedActions,
                List<Map<String, Object>> findings,
                Map<String, Object> judge,
                long durationMs,
                String timestamp) {
            this.id = id;
            this.caseId = caseId;
            this.stage = stage;
            this.operation = operation;
            this.status = status;
            this.decision = decision;
            this.severity = severity;
            this.riskScore = riskScore;
            this.nodeId = nodeId;
            this.nodeName = nodeName;
            this.reasons = reasons == null ? List.of() : List.copyOf(reasons);
            this.matchedRules = matchedRules == null ? List.of() : List.copyOf(matchedRules);
            this.suggestedActions = suggestedActions == null ? List.of() : List.copyOf(suggestedActions);
            this.findings = copyFindings(findings);
            this.judge = judge == null ? Map.of() : new LinkedHashMap<>(judge);
            this.durationMs = durationMs;
            this.timestamp = timestamp;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }

        public String getStage() { return stage; }
        public void setStage(String stage) { this.stage = stage; }

        public String getOperation() { return operation; }
        public void setOperation(String operation) { this.operation = operation; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getDecision() { return decision; }
        public void setDecision(String decision) { this.decision = decision; }

        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }

        public int getRiskScore() { return riskScore; }
        public void setRiskScore(int riskScore) { this.riskScore = riskScore; }

        public String getNodeId() { return nodeId; }
        public void setNodeId(String nodeId) { this.nodeId = nodeId; }

        public String getNodeName() { return nodeName; }
        public void setNodeName(String nodeName) { this.nodeName = nodeName; }

        public List<String> getReasons() { return reasons; }
        public void setReasons(List<String> reasons) { this.reasons = reasons == null ? List.of() : List.copyOf(reasons); }

        public List<String> getMatchedRules() { return matchedRules; }
        public void setMatchedRules(List<String> matchedRules) { this.matchedRules = matchedRules == null ? List.of() : List.copyOf(matchedRules); }

        public List<String> getSuggestedActions() { return suggestedActions; }
        public void setSuggestedActions(List<String> suggestedActions) { this.suggestedActions = suggestedActions == null ? List.of() : List.copyOf(suggestedActions); }

        public List<Map<String, Object>> getFindings() { return findings; }
        public void setFindings(List<Map<String, Object>> findings) { this.findings = copyFindings(findings); }

        public Map<String, Object> getJudge() { return judge; }
        public void setJudge(Map<String, Object> judge) { this.judge = judge == null ? Map.of() : new LinkedHashMap<>(judge); }

        public long getDurationMs() { return durationMs; }
        public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

        private static List<Map<String, Object>> copyFindings(List<Map<String, Object>> findings) {
            if (findings == null || findings.isEmpty()) {
                return List.of();
            }
            return new ArrayList<>(findings);
        }
    }

    public static class NodeExecutionStep {
        private int index;
        private String author;
        private String nodeName;
        private String input;
        private String output;
        private boolean finalResponse;

        public NodeExecutionStep() {}

        public NodeExecutionStep(String nodeName, String input, String output) {
            this(0, nodeName, nodeName, input, output, false);
        }

        public NodeExecutionStep(
                int index,
                String author,
                String nodeName,
                String input,
                String output,
                boolean finalResponse) {
            this.index = index;
            this.author = author;
            this.nodeName = nodeName;
            this.input = input;
            this.output = output;
            this.finalResponse = finalResponse;
        }

        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getNodeName() { return nodeName; }
        public void setNodeName(String nodeName) { this.nodeName = nodeName; }

        public String getInput() { return input; }
        public void setInput(String input) { this.input = input; }

        public String getOutput() { return output; }
        public void setOutput(String output) { this.output = output; }

        public boolean isFinalResponse() { return finalResponse; }
        public void setFinalResponse(boolean finalResponse) { this.finalResponse = finalResponse; }
    }

    public static class NodeExecutionEnvelope {
        private String nodeId;
        private String nodeName;
        private String outputKey;
        private Object output;
        private Map<String, Object> statePatch;
        private String status;

        public NodeExecutionEnvelope() {
            this.statePatch = Map.of();
        }

        public NodeExecutionEnvelope(
                String nodeId,
                String nodeName,
                String outputKey,
                Object output,
                Map<String, Object> statePatch,
                String status) {
            this.nodeId = nodeId;
            this.nodeName = nodeName;
            this.outputKey = outputKey;
            this.output = output;
            this.statePatch = statePatch == null ? Map.of() : Map.copyOf(statePatch);
            this.status = status;
        }

        public String getNodeId() { return nodeId; }
        public void setNodeId(String nodeId) { this.nodeId = nodeId; }

        public String getNodeName() { return nodeName; }
        public void setNodeName(String nodeName) { this.nodeName = nodeName; }

        public String getOutputKey() { return outputKey; }
        public void setOutputKey(String outputKey) { this.outputKey = outputKey; }

        public Object getOutput() { return output; }
        public void setOutput(Object output) { this.output = output; }

        public Map<String, Object> getStatePatch() { return statePatch; }
        public void setStatePatch(Map<String, Object> statePatch) { this.statePatch = statePatch == null ? Map.of() : Map.copyOf(statePatch); }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
