package com.flabs.execution_service.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.flabs.execution_service.firewall.AiFirewallGuardService;
import com.flabs.execution_service.model.WorkflowExecutionRequest;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.proxy.CompileServiceProxy;
import com.flabs.execution_service.runner.AgentRunner;
import com.flabs.execution_service.runtime.factory.CompiledNodeAgentFactory;
import com.google.adk.agents.BaseAgent;

@Service
public class NodeExecutionService {

    private static final Logger log = LoggerFactory.getLogger(NodeExecutionService.class);

    private final CompileServiceProxy compileServiceProxy;
    private final ExecutionRequestNormalizer requestNormalizer;
    private final CompiledNodeAgentFactory nodeAgentFactory;
    private final AiFirewallGuardService aiFirewallGuardService;

    public NodeExecutionService(
            CompileServiceProxy compileServiceProxy,
            ExecutionRequestNormalizer requestNormalizer,
            CompiledNodeAgentFactory nodeAgentFactory,
            AiFirewallGuardService aiFirewallGuardService) {
        this.compileServiceProxy = compileServiceProxy;
        this.requestNormalizer = requestNormalizer;
        this.nodeAgentFactory = nodeAgentFactory;
        this.aiFirewallGuardService = aiFirewallGuardService;
    }

    public String execute(UUID nodeId, WorkflowExecutionRequest request) {
        ExecutionRequestContext context = requestNormalizer.normalize(request);
        log.info("Ejecutando nodo individual nodeId={} userId={} sessionId={}",
                nodeId, context.userId(), context.sessionId());
        long start = System.currentTimeMillis();

        CompiledNode node = compileServiceProxy.compileNodeForExecution(nodeId);
        log.debug("Nodo compilado name='{}' type={}", node.name(), node.type());
        aiFirewallGuardService.validateNodePreflight(node, context);

        BaseAgent agent = nodeAgentFactory.createAgent(node);
        String result = AgentRunner.run(
                agent,
                context.userMessage(),
                context.userId(),
                context.sessionId(),
                singleNodeState(context));
        aiFirewallGuardService.validateOutput(null, null, context, result);
        log.info("Ejecucion de nodo completada nodeId={} outputChars={} durationMs={}",
                nodeId, result == null ? 0 : result.length(), System.currentTimeMillis() - start);
        return result;
    }

    private Map<String, Object> singleNodeState(ExecutionRequestContext context) {
        Map<String, Object> state = new LinkedHashMap<>(context.initialState());
        if (context.userMessage() != null && !context.userMessage().isBlank()) {
            state.putIfAbsent("input", context.userMessage());
            state.putIfAbsent("userMessage", context.userMessage());
        }
        return state;
    }
}
