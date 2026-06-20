package com.flabs.workflow_service.node.domain.enums;

import java.util.Arrays;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum CodingLaguageEnum {
    PYTHON("python"),
    JAVA("java");

    private final String value;

    CodingLaguageEnum(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static CodingLaguageEnum from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("language is required");
        }

        return Arrays.stream(values())
                .filter(language -> language.value.equalsIgnoreCase(value) || language.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported coding language: " + value));
    }
}
