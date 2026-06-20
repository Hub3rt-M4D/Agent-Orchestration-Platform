package com.flabs.execution_service.runtime.executor;

import java.util.List;
import java.util.Map;

public class UnsupportedNodeExecutors implements
        SandboxExecutor,
        ToolExecutor,
        TransformationExecutor,
        DecisionEvaluator,
        RagExecutor,
        HumanInputExecutor {

    @Override
    public SandboxExecutor.ExecutionResult execute(SandboxExecutor.ExecutionRequest request) {
        return new SandboxExecutor.ExecutionResult(
                false, null, "Sandbox executor is not configured", 0, Map.of());
    }

    @Override
    public ToolExecutor.ToolResult execute(ToolExecutor.ToolRequest request) {
        return new ToolExecutor.ToolResult(
                false, null, "Tool executor is not configured", 0, Map.of());
    }

    @Override
    public TransformationExecutor.TransformationResult execute(
            TransformationExecutor.TransformationRequest request) {
        return new TransformationExecutor.TransformationResult(
                false, null, "Transformation executor is not configured", 0, List.of());
    }

    @Override
    public DecisionEvaluator.DecisionResult evaluate(DecisionEvaluator.DecisionRequest request) {
        return new DecisionEvaluator.DecisionResult(
                false, null, null, "Decision evaluator is not configured");
    }

    @Override
    public RagExecutor.RagResult retrieve(RagExecutor.RagRequest request) {
        return new RagExecutor.RagResult(
                false, null, "RAG executor is not configured", 0, Map.of());
    }

    @Override
    public HumanInputExecutor.HumanInputResult requestInput(
            HumanInputExecutor.HumanInputRequest request) {
        return new HumanInputExecutor.HumanInputResult(
                false, null, "Human input executor is not configured", 0, Map.of());
    }
}
