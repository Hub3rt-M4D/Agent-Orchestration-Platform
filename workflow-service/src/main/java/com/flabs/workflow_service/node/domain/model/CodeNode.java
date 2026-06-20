package com.flabs.workflow_service.node.domain.model;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CodeNode extends Node {

    @NotNull
    private final CodingLaguageEnum language;
    @NotBlank
    @Size(min = 1, max = 100)
    private final String runtime;
    @NotBlank
    @Size(min = 1, max = 50000)
    private final String content;
    private final Map<String, String> inputMapping;
    @NotBlank
    @Size(min = 1, max = 200)
    private final String outputKey;
    private final Map<String, Object> outputSchema;
    private final UUID sandboxPolicyId;

    public CodeNode(NodeFields fields, CodingLaguageEnum language, String content) {
        this(fields, language, defaultRuntime(language), content, Map.of(), "code.output", Map.of(), null);
    }

    public CodeNode(
            NodeFields fields,
            CodingLaguageEnum language,
            String runtime,
            String content,
            Map<String, String> inputMapping,
            String outputKey,
            Map<String, Object> outputSchema,
            UUID sandboxPolicyId) {
        super(NodeType.CODE_NODE, fields);

        this.language = Objects.requireNonNull(language, "language is required");
        this.runtime = runtime == null || runtime.isBlank() ? defaultRuntime(language) : runtime;
        this.content = content;
        this.inputMapping = inputMapping == null ? Map.of() : Map.copyOf(inputMapping);
        this.outputKey = outputKey == null || outputKey.isBlank() ? "code.output" : outputKey;
        this.outputSchema = outputSchema == null ? Map.of() : Map.copyOf(outputSchema);
        this.sandboxPolicyId = sandboxPolicyId;
    }

    public CodingLaguageEnum getLanguage() {
        return language;
    }

    public String getRuntime() {
        return runtime;
    }

    public String getContent() {
        return content;
    }

    public Map<String, String> getInputMapping() {
        return inputMapping;
    }

    public String getOutputKey() {
        return outputKey;
    }

    public Map<String, Object> getOutputSchema() {
        return outputSchema;
    }

    public UUID getSandboxPolicyId() {
        return sandboxPolicyId;
    }

    private static String defaultRuntime(CodingLaguageEnum language) {
        CodingLaguageEnum resolvedLanguage = Objects.requireNonNull(language, "language is required");
        return switch (resolvedLanguage) {
            case PYTHON -> "python:3.12";
            case JAVA -> "java:21";
        };
    }
}
