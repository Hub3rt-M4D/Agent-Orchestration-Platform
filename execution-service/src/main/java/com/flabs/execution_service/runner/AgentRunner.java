package com.flabs.execution_service.runner;

import com.flabs.execution_service.exceptions.AgentExecutionException;
import com.flabs.execution_service.runtime.state.WorkflowStateContract;
import com.flabs.execution_service.wrapper.NodeWrapper;
import com.google.adk.agents.BaseAgent;
import com.google.adk.events.Event;
import com.google.adk.runner.InMemoryRunner;
import com.google.adk.sessions.Session;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Flowable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wrapper around Google ADK's {@link InMemoryRunner} that executes an LLM agent
 * from a single {@link AgentRunRequest} object parameter.
 *
 * <p>
 * Usage:
 *
 * <pre>{@code
 * AgentRunRequest request = AgentRunRequest.builder()
 *         .agentConfig(new LlmAgentMapper("my-agent", "desc", "gemini-2.0-flash", "You are helpful."))
 *         .userMessage("What is the capital of France?")
 *         .build();
 *
 * String response = AgentRunner.run(request);
 * }</pre>
 */
public class AgentRunner {

    private static final Logger log = LoggerFactory.getLogger(AgentRunner.class);

    private AgentRunner() {
    }

    /**
     * Runs the agent defined in {@code request} against the provided user message
     * and returns the final text response.
     *
     * @param request the run request containing agent config and user message
     * @return the agent's text response
     * @throws AgentExecutionException if the agent produces no output
     */
    public static String run(AgentRunRequest request) {
        BaseAgent agent = NodeWrapper.wrapLlmAgent(request.getAgentConfig());
        return run(agent, request.getUserMessage(), request.getUserId(), request.getSessionId(), Map.of());
    }

    public static String run(
            BaseAgent agent,
            String userMessage,
            String userId,
            String sessionId,
            Map<String, Object> initialState) {
        return runDetailed(agent, userMessage, userId, sessionId, initialState).finalOutput();
    }

    public static RunResult runDetailed(
            BaseAgent agent,
            String userMessage,
            String userId,
            String sessionId,
            Map<String, Object> initialState) {
        InMemoryRunner runner = new InMemoryRunner(agent, agent.name());
        Map<String, Object> safeInitialState = initialState == null ? Map.of() : initialState;
        String safeUserMessage = userMessage == null ? "" : userMessage;

        Session session = runner.sessionService()
                .createSession(agent.name(), userId, safeInitialState, sessionId)
                .blockingGet();

        log.debug("Sesion ADK iniciada agentName='{}' userId={} sessionId={} initialStateKeys={}",
                agent.name(), userId, session.id(),
                safeInitialState.isEmpty() ? "none" : safeInitialState.keySet());

        Content userContent = Content.fromParts(Part.fromText(safeUserMessage));
        Flowable<Event> events = runner.runAsync(userId, session.id(), userContent);
        return collectRunResult(events, session, safeUserMessage);
    }

    private static String collectFinalText(Flowable<Event> events, Session session, String userMessage) {
        return collectRunResult(events, session, userMessage).finalOutput();
    }

    private static RunResult collectRunResult(Flowable<Event> events, Session session, String userMessage) {
        List<String> finalParts = new ArrayList<>();
        List<String> lastEventText = new ArrayList<>();
        List<RunStep> steps = new ArrayList<>();
        List<RunEnvelope> envelopes = new ArrayList<>();
        int[] eventCount = { 0 };

        events.blockingForEach(event -> {
            eventCount[0]++;
            List<String> eventTexts = new ArrayList<>();
            event.content()
                    .flatMap(Content::parts)
                    .ifPresent(parts -> {
                        List<String> texts = parts.stream()
                                .filter(p -> p.text().isPresent())
                                .map(p -> p.text().get())
                                .toList();
                        eventTexts.addAll(texts);
                        if (!texts.isEmpty()) {
                            lastEventText.clear();
                            lastEventText.addAll(texts);
                        }
                        if (event.finalResponse()) {
                            finalParts.addAll(texts);
                            log.debug("Respuesta final del agente recibida eventIndex={} chars={}",
                                    eventCount[0], texts.stream().mapToInt(String::length).sum());
                        }
                    });

            String output = String.join("", eventTexts);
            Map<String, Object> statePatch = event.actions() == null
                    ? Map.of()
                    : new LinkedHashMap<>(event.actions().stateDelta());
            if (!output.isBlank() || !statePatch.isEmpty()) {
                steps.add(new RunStep(
                        eventCount[0],
                        event.author(),
                        event.author(),
                        userMessage,
                        output,
                        event.finalResponse()));

                statePatch.forEach((key, value) -> {
                    if (isInternalContractKey(key)) {
                        return;
                    }
                    envelopes.add(new RunEnvelope(
                            null,
                            event.author(),
                            key,
                            value,
                            Map.of(key, value),
                            event.finalResponse() ? "final" : "ok"));
                });
            }
        });

        log.debug("Stream del agente completado totalEvents={} hasFinalResponse={}",
                eventCount[0], !finalParts.isEmpty());

        // Explicit workflow.output in state takes priority (e.g. tool result mapped as
        // final output)
        Object explicitOutput = session.state().get("workflow.output");
        if (explicitOutput != null && !explicitOutput.toString().isBlank()) {
            return new RunResult(explicitOutput.toString(), steps, envelopes);
        }
        if (!finalParts.isEmpty())
            return new RunResult(String.join("", finalParts), steps, envelopes);
        // Workflows sin nodo LLM no producen finalResponse — devolvemos el ultimo texto
        // de estado.
        return new RunResult(String.join("", lastEventText), steps, envelopes);
    }

    private static boolean isInternalContractKey(String key) {
        return WorkflowStateContract.INPUTS.equals(key)
                || WorkflowStateContract.INPUT.equals(key)
                || WorkflowStateContract.NODES.equals(key)
                || WorkflowStateContract.WORKFLOW.equals(key)
                || WorkflowStateContract.TRIGGER.equals(key);
    }

    /**
     * Runs the agent and returns a {@link Flowable} stream of all {@link Event}s,
     * allowing callers to handle intermediate steps, tool calls, or streaming
     * output.
     *
     * @param request the run request containing agent config and user message
     * @return a reactive stream of ADK events
     */
    public static Flowable<Event> runStreaming(AgentRunRequest request) {
        BaseAgent agent = NodeWrapper.wrapLlmAgent(request.getAgentConfig());
        return runStreaming(
                agent,
                request.getUserMessage(),
                request.getUserId(),
                request.getSessionId(),
                Map.of());
    }

    public static Flowable<Event> runStreaming(
            BaseAgent agent,
            String userMessage,
            String userId,
            String sessionId,
            Map<String, Object> initialState) {
        InMemoryRunner runner = new InMemoryRunner(agent, agent.name());
        Map<String, Object> safeInitialState = initialState == null ? Map.of() : initialState;
        String safeUserMessage = userMessage == null ? "" : userMessage;

        Session session = runner.sessionService()
                .createSession(agent.name(), userId, safeInitialState, sessionId)
                .blockingGet();

        log.debug("Sesion ADK iniciada agentName='{}' userId={} sessionId={} initialStateKeys={}",
                agent.name(), userId, session.id(),
                safeInitialState.isEmpty() ? "none" : safeInitialState.keySet());

        Content userContent = Content.fromParts(Part.fromText(safeUserMessage));

        return runner.runAsync(userId, session.id(), userContent);
    }

    public record RunResult(
            String finalOutput,
            List<RunStep> steps,
            List<RunEnvelope> envelopes) {
    }

    public record RunStep(
            int index,
            String author,
            String nodeName,
            String input,
            String output,
            boolean finalResponse) {
    }

    public record RunEnvelope(
            String nodeId,
            String nodeName,
            String outputKey,
            Object output,
            Map<String, Object> statePatch,
            String status) {
    }
}
