package com.flabs.execution_service.runtime.executor;

import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.proxy.CodeExecutionProxy;

import feign.FeignException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class RemoteSandboxExecutorTest {

    @Mock  CodeExecutionProxy proxy;
    @Mock  ObjectMapper objectMapper;

    @InjectMocks RemoteSandboxExecutor executor;

    // ── helpers ──────────────────────────────────────────────────────────────

    private SandboxExecutor.ExecutionRequest req(
            String language, String code, Duration timeout, Map<String, Object> inputs) {
        return new SandboxExecutor.ExecutionRequest(
                UUID.randomUUID(), language, code, inputs, timeout, null);
    }

    private CodeExecutionProxy.SandboxExecResponse okResponse(String output) {
        return new CodeExecutionProxy.SandboxExecResponse(true, "ctr-1", "python", output, 0);
    }

    private CodeExecutionProxy.SandboxExecResponse failResponse(int exitCode) {
        return new CodeExecutionProxy.SandboxExecResponse(false, "ctr-1", "python", "", exitCode);
    }

    // ── language mapping ─────────────────────────────────────────────────────

    @Test
    void pythonLanguage_mapsToRuntimePython() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "pass", Duration.ofSeconds(5), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().runtime()).isEqualTo("python");
    }

    @Test
    void javascriptLanguage_mapsToRuntimeNodejs() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(
                new CodeExecutionProxy.SandboxExecResponse(true, "c", "nodejs", "ok", 0));

        executor.execute(req("javascript", "console.log(1)", Duration.ofSeconds(5), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().runtime()).isEqualTo("nodejs");
    }

    @Test
    void jsAlias_mapsToRuntimeNodejs() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(
                new CodeExecutionProxy.SandboxExecResponse(true, "c", "nodejs", "ok", 0));

        executor.execute(req("JS", "1", Duration.ofSeconds(5), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().runtime()).isEqualTo("nodejs");
    }

    @Test
    void nullLanguage_defaultsToPython() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req(null, "pass", Duration.ofSeconds(5), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().runtime()).isEqualTo("python");
    }

    @Test
    void unknownLanguage_defaultsToPython() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("ruby", "puts 1", Duration.ofSeconds(5), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().runtime()).isEqualTo("python");
    }

    // ── timeout conversion ────────────────────────────────────────────────────

    @Test
    void timeout_convertsMillisToSeconds() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "pass", Duration.ofMillis(15_000), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().timeoutSeconds()).isEqualTo(15);
    }

    @Test
    void timeout_clampsToMinimumOneSecond() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "pass", Duration.ofMillis(200), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().timeoutSeconds()).isEqualTo(1);
    }

    // ── input injection ───────────────────────────────────────────────────────

    @Test
    void emptyInputs_noPreampleAdded() throws Exception {
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "print('hi')", Duration.ofSeconds(5), Map.of()));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().code()).isEqualTo("print('hi')");
    }

    @Test
    void nullInputs_noPreambleAdded() throws Exception {
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "print('hi')", Duration.ofSeconds(5), null));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());
        assertThat(cap.getValue().code()).isEqualTo("print('hi')");
    }

    @Test
    void pythonWithInputs_injectsPreambleWithBase64EncodedJson() throws Exception {
        Map<String, Object> inputs = Map.of("x", 42, "name", "test");
        ObjectMapper real = new ObjectMapper();
        byte[] jsonBytes = real.writeValueAsBytes(inputs);
        when(objectMapper.writeValueAsBytes(inputs)).thenReturn(jsonBytes);
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "print(inputs['x'])", Duration.ofSeconds(5), inputs));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());

        String code = cap.getValue().code();
        assertThat(code).startsWith("import json as _j, base64 as _b\ninputs = _j.loads(_b.b64decode(\"");
        assertThat(code).endsWith("\"))\nprint(inputs['x'])");

        // Extract base64 and verify it decodes back to the original inputs
        String b64 = code.substring(
                code.indexOf("_b.b64decode(\"") + 14,
                code.indexOf("\"))\n"));
        @SuppressWarnings("unchecked")
        Map<String, Object> decoded = real.readValue(Base64.getDecoder().decode(b64), Map.class);
        assertThat(decoded).containsEntry("x", 42).containsEntry("name", "test");
    }

    @Test
    void nodejsWithInputs_injectsJsBufferPreamble() throws Exception {
        Map<String, Object> inputs = Map.of("msg", "hello");
        ObjectMapper real = new ObjectMapper();
        byte[] jsonBytes = real.writeValueAsBytes(inputs);
        when(objectMapper.writeValueAsBytes(inputs)).thenReturn(jsonBytes);
        when(proxy.exec(any())).thenReturn(
                new CodeExecutionProxy.SandboxExecResponse(true, "c", "nodejs", "ok", 0));

        executor.execute(req("nodejs", "console.log(inputs.msg)", Duration.ofSeconds(5), inputs));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());

        String code = cap.getValue().code();
        assertThat(code).startsWith("const inputs = JSON.parse(Buffer.from(\"");
        assertThat(code).contains(", \"base64\").toString());\n");
        assertThat(code).endsWith("console.log(inputs.msg)");

        // Decode and verify inputs
        String b64 = code.substring(
                code.indexOf("Buffer.from(\"") + 13,
                code.indexOf("\", \"base64\")"));
        @SuppressWarnings("unchecked")
        Map<String, Object> decoded = real.readValue(Base64.getDecoder().decode(b64), Map.class);
        assertThat(decoded).containsEntry("msg", "hello");
    }

    @Test
    void inputsWithSpecialCharacters_base64EncodingHandlesSafely() throws Exception {
        Map<String, Object> inputs = Map.of("sql", "SELECT * FROM t WHERE name='O''Brien'");
        ObjectMapper real = new ObjectMapper();
        byte[] jsonBytes = real.writeValueAsBytes(inputs);
        when(objectMapper.writeValueAsBytes(inputs)).thenReturn(jsonBytes);
        when(proxy.exec(any())).thenReturn(okResponse("ok"));

        executor.execute(req("python", "pass", Duration.ofSeconds(5), inputs));

        ArgumentCaptor<CodeExecutionProxy.SandboxExecRequest> cap =
                ArgumentCaptor.forClass(CodeExecutionProxy.SandboxExecRequest.class);
        verify(proxy).exec(cap.capture());

        String code = cap.getValue().code();
        String b64 = code.substring(
                code.indexOf("_b.b64decode(\"") + 14,
                code.indexOf("\"))\n"));
        @SuppressWarnings("unchecked")
        Map<String, Object> decoded = real.readValue(Base64.getDecoder().decode(b64), Map.class);
        assertThat((String) decoded.get("sql")).contains("O''Brien");
    }

    // ── result mapping ────────────────────────────────────────────────────────

    @Test
    void successfulExecution_returnsSuccessResult() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(
                new CodeExecutionProxy.SandboxExecResponse(true, "ctr-99", "python", "42\n", 0));

        SandboxExecutor.ExecutionResult result =
                executor.execute(req("python", "print(42)", Duration.ofSeconds(5), Map.of()));

        assertThat(result.success()).isTrue();
        assertThat(result.output()).isEqualTo("42\n");
        assertThat(result.errorMessage()).isNull();
        assertThat((String) result.metadata().get("containerId")).isEqualTo("ctr-99");
        assertThat((String) result.metadata().get("runtime")).isEqualTo("python");
    }

    @Test
    void failedExecution_returnsFailureResultWithExitCode() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        when(proxy.exec(any())).thenReturn(failResponse(1));

        SandboxExecutor.ExecutionResult result =
                executor.execute(req("python", "raise ValueError()", Duration.ofSeconds(5), Map.of()));

        assertThat(result.success()).isFalse();
        assertThat(result.errorMessage()).isEqualTo("Exit code 1");
    }

    @Test
    void sandboxUnavailable_feignException_returnsFailureResult() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenReturn("{}".getBytes());
        FeignException feignEx = mock(FeignException.class);
        when(feignEx.getMessage()).thenReturn("Connection refused");
        when(proxy.exec(any())).thenThrow(feignEx);

        SandboxExecutor.ExecutionResult result =
                executor.execute(req("python", "pass", Duration.ofSeconds(5), Map.of()));

        assertThat(result.success()).isFalse();
        assertThat(result.errorMessage()).contains("Connection refused");
    }

    @Test
    void objectMapperException_returnsFailureResult() throws Exception {
        when(objectMapper.writeValueAsBytes(any())).thenThrow(new RuntimeException("serialize fail"));

        SandboxExecutor.ExecutionResult result =
                executor.execute(req("python", "pass", Duration.ofSeconds(5), Map.of("k", "v")));

        assertThat(result.success()).isFalse();
        assertThat(result.errorMessage()).contains("serialize fail");
    }
}
