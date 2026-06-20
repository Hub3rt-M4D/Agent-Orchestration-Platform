package com.flabs.ai_firewall.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import com.flabs.ai_firewall.api.FirewallAnalysisRequest;

public final class FirewallInspection {

    private static final List<String> SENSITIVE_KEYS = List.of(
            "api_key",
            "apikey",
            "authorization",
            "bearer",
            "credential",
            "password",
            "private_key",
            "secret",
            "token");

    private static final List<Pattern> SENSITIVE_VALUES = List.of(
            Pattern.compile("-----BEGIN [A-Z ]*PRIVATE KEY-----"),
            Pattern.compile("(?i)\\bsk-[A-Za-z0-9_-]{20,}\\b"),
            Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b"),
            Pattern.compile("(?i)\\bxox[baprs]-[A-Za-z0-9-]{20,}\\b"),
            Pattern.compile("\\bAIza[0-9A-Za-z_-]{20,}\\b"));

    private FirewallInspection() {
    }

    public static String nodeType(Map<String, Object> node) {
        return text(node.get("type")).orElse("").toUpperCase(Locale.ROOT);
    }

    public static List<Map<String, Object>> nodes(FirewallAnalysisRequest request) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (request.node() != null && !request.node().isEmpty()) {
            result.add(request.node());
        }
        if (request.nodes() != null && !request.nodes().isEmpty()) {
            result.addAll(request.nodes());
        }
        return result;
    }

    public static Map<String, Object> nodeSpec(Map<String, Object> node) {
        Object spec = node.get("spec");
        if (spec == null) {
            spec = node.get("config");
        }
        return asMap(spec);
    }

    public static Optional<String> text(Object value) {
        if (value == null) {
            return Optional.empty();
        }
        String result = value.toString();
        return result.isBlank() ? Optional.empty() : Optional.of(result);
    }

    public static Optional<String> firstText(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            Optional<String> value = text(source.get(key));
            if (value.isPresent()) {
                return value;
            }
        }
        return Optional.empty();
    }

    public static boolean bool(Map<String, Object> source, String key) {
        Object value = source.get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return false;
    }

    public static Map<String, Object> asMap(Object value) {
        if (!(value instanceof Map<?, ?> input)) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        input.forEach((key, mapValue) -> {
            if (key != null) {
                result.put(key.toString(), mapValue);
            }
        });
        return result;
    }

    public static List<String> findSensitiveSignals(Object value, int limit) {
        List<String> signals = new ArrayList<>();
        inspectSensitive(value, "$", signals, Math.max(1, limit));
        return signals;
    }

    public static String joinedText(Object value) {
        StringBuilder builder = new StringBuilder();
        appendText(value, builder);
        return builder.toString();
    }

    public static boolean containsAny(String text, List<String> needles) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = text.toLowerCase(Locale.ROOT);
        return needles.stream().anyMatch(needle -> normalized.contains(needle.toLowerCase(Locale.ROOT)));
    }

    private static void inspectSensitive(Object value, String path, List<String> signals, int limit) {
        if (signals.size() >= limit || value == null) {
            return;
        }
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, mapValue) -> {
                if (signals.size() >= limit) {
                    return;
                }
                String keyText = key == null ? "" : key.toString();
                String lowerKey = keyText.toLowerCase(Locale.ROOT);
                if (isSensitiveKey(lowerKey)) {
                    signals.add(path + "." + keyText);
                    return;
                }
                inspectSensitive(mapValue, path + "." + keyText, signals, limit);
            });
            return;
        }
        if (value instanceof Collection<?> collection) {
            int index = 0;
            for (Object item : collection) {
                inspectSensitive(item, path + "[" + index + "]", signals, limit);
                index++;
                if (signals.size() >= limit) {
                    return;
                }
            }
            return;
        }
        String text = value.toString();
        if (SENSITIVE_VALUES.stream().anyMatch(pattern -> pattern.matcher(text).find())) {
            signals.add(path);
        }
    }

    private static boolean isSensitiveKey(String lowerKey) {
        if (SENSITIVE_KEYS.contains(lowerKey)) {
            return true;
        }
        return lowerKey.endsWith("secret")
                || lowerKey.endsWith("_secret")
                || lowerKey.endsWith("-secret")
                || lowerKey.endsWith("password")
                || lowerKey.endsWith("_password")
                || lowerKey.endsWith("-password")
                || lowerKey.endsWith("token")
                || lowerKey.endsWith("_token")
                || lowerKey.endsWith("-token")
                || lowerKey.endsWith("apikey")
                || lowerKey.endsWith("api_key")
                || lowerKey.endsWith("privatekey")
                || lowerKey.endsWith("private_key");
    }

    private static void appendText(Object value, StringBuilder builder) {
        if (value == null) {
            return;
        }
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, mapValue) -> {
                if (key != null) {
                    builder.append(' ').append(key);
                }
                appendText(mapValue, builder);
            });
            return;
        }
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> appendText(item, builder));
            return;
        }
        builder.append(' ').append(value);
    }
}
