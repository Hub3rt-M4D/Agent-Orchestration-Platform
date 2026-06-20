package com.flabs.execution_service.config;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.proxy.McpRegistryProxy;
import com.flabs.execution_service.proxy.VaultProxy;
import com.flabs.execution_service.runtime.executor.DecisionEvaluator;
import com.flabs.execution_service.runtime.executor.HumanInputExecutor;
import com.flabs.execution_service.runtime.executor.RagExecutor;
import com.flabs.execution_service.runtime.executor.SandboxExecutor;
import com.flabs.execution_service.runtime.executor.ToolExecutor;
import com.flabs.execution_service.runtime.executor.TransformationExecutor;
import com.flabs.execution_service.runtime.executor.UnsupportedNodeExecutors;
import com.flabs.execution_service.runtime.factory.CompiledNodeAgentFactory;
import com.flabs.execution_service.runtime.factory.DecisionNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.HumanInTheLoopNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.InternalToolNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.LlmNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.McpToolsetFactory;
import com.flabs.execution_service.runtime.factory.ParallelExecutionNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.RagNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.RagToolsetFactory;
import com.flabs.execution_service.runtime.factory.SandboxedCodeNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.TransformationNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.TriggerNodeAdkFactory;
import com.flabs.execution_service.runtime.factory.UnsupportedWorkflowAgentNodeAdkFactory;

@Configuration
public class ExecutionRuntimeConfig {

    @Bean
    public CompiledNodeAgentFactory compiledNodeAgentFactory(
            ObjectMapper objectMapper,
            ExecutionProperties properties,
            McpRegistryProxy mcpRegistryProxy,
            VaultProxy vaultProxy,
            ObjectProvider<SandboxExecutor> sandboxExecutor,
            ObjectProvider<ToolExecutor> toolExecutor,
            ObjectProvider<TransformationExecutor> transformationExecutor,
            ObjectProvider<DecisionEvaluator> decisionEvaluator,
            ObjectProvider<RagExecutor> ragExecutor,
            ObjectProvider<HumanInputExecutor> humanInputExecutor) {
        UnsupportedNodeExecutors fallback = new UnsupportedNodeExecutors();
        McpToolsetFactory mcpToolsetFactory = new McpToolsetFactory(
                mcpRegistryProxy,
                vaultProxy,
                objectMapper);
        RagExecutor resolvedRagExecutor = ragExecutor.getIfAvailable(() -> fallback);
        RagToolsetFactory ragToolsetFactory = new RagToolsetFactory(resolvedRagExecutor);
        return new CompiledNodeAgentFactory(
                objectMapper,
                List.of(
                        new LlmNodeAdkFactory(
                                properties.getAi().getDefaultModel(), mcpToolsetFactory, ragToolsetFactory),
                        new SandboxedCodeNodeAdkFactory(sandboxExecutor.getIfAvailable(() -> fallback)),
                        new DecisionNodeAdkFactory(decisionEvaluator.getIfAvailable(() -> fallback)),
                        new HumanInTheLoopNodeAdkFactory(humanInputExecutor.getIfAvailable(() -> fallback)),
                        new ParallelExecutionNodeAdkFactory(),
                        new RagNodeAdkFactory(resolvedRagExecutor),
                        new InternalToolNodeAdkFactory(toolExecutor.getIfAvailable(() -> fallback)),
                        new TransformationNodeAdkFactory(
                                transformationExecutor.getIfAvailable(() -> fallback)),
                        new TriggerNodeAdkFactory(),
                        new UnsupportedWorkflowAgentNodeAdkFactory()));
    }
}
