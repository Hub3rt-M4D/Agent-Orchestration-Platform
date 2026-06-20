package com.flabs.execution_service.model.compiled;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NodeSpecs {

    private NodeSpecs() {
    }

    public record LlmNodeSpec(
            String model,
            String instructions,
            int temperature,
            int topP,
            int maxTokens,
            boolean useTools,
            List<ToolNodeSpec> toolNodes,
            List<RagToolSpec> ragToolNodes,
            String outputKey) {

        public LlmNodeSpec {
            toolNodes = toolNodes == null ? List.of() : List.copyOf(toolNodes);
            ragToolNodes = ragToolNodes == null ? List.of() : List.copyOf(ragToolNodes);
        }
    }

    /**
     * A RAG node attached to an AI node via the {@code __ai_tool_attachment}
     * edge, exposed to the LLM as a callable search tool. Carries the RAG
     * node's retrieval settings; {@code queryKey}/{@code outputKey} are unused
     * in tool mode (the LLM supplies the query) but kept so the compiled spec
     * deserialises cleanly.
     */
    public record RagToolSpec(
            String nodeId,
            int topK,
            int similarityThreshold,
            String reranker,
            int chunkOverlap,
            Map<String, Object> scopePermissions,
            String queryKey,
            String outputKey) {

        public RagToolSpec {
            scopePermissions = scopePermissions == null ? Map.of() : Map.copyOf(scopePermissions);
        }
    }

    public record CodeNodeSpec(
            String language,
            String content,
            List<String> inputKeys,
            String outputKey,
            SandboxPolicy sandboxPolicy) {

        public CodeNodeSpec {
            inputKeys = inputKeys == null ? List.of() : List.copyOf(inputKeys);
            sandboxPolicy = sandboxPolicy == null ? SandboxPolicy.lockedDown() : sandboxPolicy;
        }
    }

    public record DecisionNodeSpec(
            String expression,
            String mode,
            String resultKey) {
    }

    public record HumanInTheLoopNodeSpec(
            String userPrompt,
            String answerType,
            Map<String, Object> answerOptions,
            float timeoutSec,
            String timeoutAction,
            Map<String, Object> defaultAnswer,
            String assignedRole,
            UUID assignedUserId,
            boolean saveResponse,
            String outputKey) {

        public HumanInTheLoopNodeSpec {
            answerOptions = answerOptions == null ? Map.of() : Map.copyOf(answerOptions);
            defaultAnswer = defaultAnswer == null ? Map.of() : Map.copyOf(defaultAnswer);
        }
    }

    public record ParallelExecutionNodeSpec(
            List<UUID> executionNodes,
            String mergeStrategy) {

        public ParallelExecutionNodeSpec {
            executionNodes = executionNodes == null ? List.of() : List.copyOf(executionNodes);
            mergeStrategy = mergeStrategy == null || mergeStrategy.isBlank()
                    ? "shared_state"
                    : mergeStrategy;
        }
    }

    public record RagNodeSpec(
            int topK,
            int similarityThreshold,
            String reranker,
            int chunkOverlap,
            Map<String, Object> scopePermissions,
            String queryKey,
            String outputKey) {

        public RagNodeSpec {
            scopePermissions = scopePermissions == null ? Map.of() : Map.copyOf(scopePermissions);
        }
    }

    public record ToolNodeSpec(
            String model,
            String instructions,
            List<UUID> serverIds,
            Map<String, List<String>> toolNamesByServer,
            String outputKey) {

        public ToolNodeSpec {
            serverIds = serverIds == null ? List.of() : List.copyOf(serverIds);
            if (toolNamesByServer == null) {
                toolNamesByServer = Map.of();
            } else {
                toolNamesByServer = toolNamesByServer.entrySet().stream()
                        .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                        .collect(java.util.stream.Collectors.toUnmodifiableMap(
                                Map.Entry::getKey,
                                entry -> List.copyOf(entry.getValue())));
            }
        }
    }

    public record InternalToolNodeSpec(
            String application,
            String toolName,
            Map<String, String> inputMapping,
            Map<String, String> outputMapping,
            String outputKey) {

        public InternalToolNodeSpec {
            inputMapping = inputMapping == null ? Map.of() : Map.copyOf(inputMapping);
            outputMapping = outputMapping == null ? Map.of() : Map.copyOf(outputMapping);
        }
    }

    public record TransformationNodeSpec(
            String transformationType,
            String expression,
            Map<String, Object> inputSchema,
            Map<String, Object> outputSchema,
            List<String> inputKeys,
            String outputKey) {

        public TransformationNodeSpec {
            inputSchema = inputSchema == null ? Map.of() : Map.copyOf(inputSchema);
            outputSchema = outputSchema == null ? Map.of() : Map.copyOf(outputSchema);
            inputKeys = inputKeys == null ? List.of() : List.copyOf(inputKeys);
        }
    }

    public record TriggerNodeSpec(
            String triggerType,
            Map<String, Object> configuration,
            String payloadKey) {

        public TriggerNodeSpec {
            configuration = configuration == null ? Map.of() : Map.copyOf(configuration);
        }
    }
}
