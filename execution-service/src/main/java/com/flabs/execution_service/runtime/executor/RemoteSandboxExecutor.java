package com.flabs.execution_service.runtime.executor;

import java.util.Base64;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.proxy.CodeExecutionProxy;

@Component
public class RemoteSandboxExecutor implements SandboxExecutor {

    private static final Logger log = LoggerFactory.getLogger(RemoteSandboxExecutor.class);

    private final CodeExecutionProxy proxy;
    private final ObjectMapper objectMapper;

    public RemoteSandboxExecutor(CodeExecutionProxy proxy, ObjectMapper objectMapper) {
        this.proxy = proxy;
        this.objectMapper = objectMapper;
    }

    @Override
    public ExecutionResult execute(ExecutionRequest request) {
        log.debug("Enviando codigo a sandbox nodeId={} lang={} timeoutMs={}",
                request.nodeId(), request.language(), request.timeout().toMillis());
        try {
            String runtime = mapRuntime(request.language());
            int timeoutSeconds = Math.max(1, (int) (request.timeout().toMillis() / 1000));
            String codeWithInputs = injectInputs(request.content(), request.inputs(), runtime);

            CodeExecutionProxy.SandboxExecResponse response = proxy.exec(
                    new CodeExecutionProxy.SandboxExecRequest(codeWithInputs, runtime, timeoutSeconds));

            if (response.success()) {
                log.debug("Sandbox ejecutado correctamente nodeId={}", request.nodeId());
            } else {
                log.warn("Sandbox retorno error nodeId={} lang={} exitCode={}",
                        request.nodeId(), request.language(), response.exitCode());
            }

            return new ExecutionResult(
                    response.success(),
                    response.output(),
                    response.success() ? null : sandboxErrorMessage(response),
                    0,
                    Map.of("containerId", response.containerId() != null ? response.containerId() : "",
                           "runtime",     response.runtime()     != null ? response.runtime()     : runtime));

        } catch (Exception e) {
            log.warn("Fallo comunicacion con sandbox-lifecicle-service nodeId={} lang={} error='{}'",
                    request.nodeId(), request.language(), e.getMessage());
            return new ExecutionResult(false, null, e.getMessage(), 0, Map.of());
        }
    }

    // Prepends `inputs = {...}` so user code can read workflow state values.
    // Base64-encodes the JSON to be safe against any characters in values.
    private String injectInputs(String code, Map<String, Object> inputs, String runtime) throws Exception {
        if (inputs == null || inputs.isEmpty()) return code;
        String b64 = Base64.getEncoder().encodeToString(
                objectMapper.writeValueAsBytes(inputs));
        String preamble = switch (runtime) {
            case "nodejs" ->
                "const inputs = JSON.parse(Buffer.from(\"" + b64 + "\", \"base64\").toString());\n";
            default ->
                "import json as _j, base64 as _b\ninputs = _j.loads(_b.b64decode(\"" + b64 + "\"))\n";
        };
        return preamble + code;
    }

    private String mapRuntime(String language) {
        if (language == null) return "python";
        return switch (language.toLowerCase()) {
            case "javascript", "js", "node", "nodejs" -> "nodejs";
            default -> "python";
        };
    }

    private String sandboxErrorMessage(CodeExecutionProxy.SandboxExecResponse response) {
        String exitCode = response.exitCode() == null ? "unknown" : response.exitCode().toString();
        String output = response.output();
        if (output == null || output.isBlank()) {
            return "Exit code " + exitCode;
        }
        return "Exit code " + exitCode + ": " + output.strip();
    }
}
