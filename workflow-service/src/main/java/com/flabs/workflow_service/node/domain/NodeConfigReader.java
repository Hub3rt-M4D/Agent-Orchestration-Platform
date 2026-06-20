package com.flabs.workflow_service.node.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class NodeConfigReader {

    private final Map<String, Object> config;

    public NodeConfigReader(Map<String, Object> config) {
        if (config == null) {
            throw new IllegalArgumentException("Config cannot be null");
        }
        this.config = config;
    }

    public String getString(String key) {
        Object value = config.get(key);
        if (!(value instanceof String stringValue)) {
            throw new IllegalArgumentException("Invalid or missing string for key: " + key);
        }
        return stringValue;
    }

    public String getOptionalString(String key) {
        Object value = config.get(key);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String stringValue)) {
            throw new IllegalArgumentException("Invalid string for key: " + key);
        }
        return stringValue;
    }

    public Integer getInt(String key) {
        Object value = config.get(key);
        if (!(value instanceof Number numberValue)) {
            throw new IllegalArgumentException("Invalid or missing number for key: " + key);
        }
        return numberValue.intValue();
    }

    public Integer getOptionalInt(String key) {
        Object value = config.get(key);
        if (value == null) {
            return null;
        }
        if (!(value instanceof Number numberValue)) {
            throw new IllegalArgumentException("Invalid number for key: " + key);
        }
        return numberValue.intValue();
    }

    public UUID getUuid(String key) {
        Object value = config.get(key);
        if (value instanceof UUID uuidValue) {
            return uuidValue;
        }
        if (value instanceof String stringValue) {
            try {
                return UUID.fromString(stringValue);
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Invalid UUID for key: " + key, exception);
            }
        }
        throw new IllegalArgumentException("Invalid or missing UUID for key: " + key);
    }

    public UUID getOptionalUuid(String key) {
        Object value = config.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuidValue) {
            return uuidValue;
        }
        if (value instanceof String stringValue) {
            try {
                return UUID.fromString(stringValue);
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Invalid UUID for key: " + key, exception);
            }
        }
        throw new IllegalArgumentException("Invalid UUID for key: " + key);
    }

    public Boolean getBoolean(String key) {
        Object value = config.get(key);
        if (!(value instanceof Boolean booleanValue)) {
            throw new IllegalArgumentException("Invalid or missing boolean for key: " + key);
        }
        return booleanValue;
    }

    public <E extends Enum<E>> E getEnum(String key, Class<E> enumClass) {
        String value = getString(key);
        try {
            return Enum.valueOf(enumClass, value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid enum value for key: " + key + ": " + value, exception);
        }
    }

    public List<UUID> getUuidList(String key) {
        Object value = config.get(key);
        if (!(value instanceof List<?> values)) {
            throw new IllegalArgumentException("Invalid or missing list for key: " + key);
        }

        List<UUID> uuidValues = new ArrayList<>(values.size());
        for (Object item : values) {
            if (item instanceof UUID uuidValue) {
                uuidValues.add(uuidValue);
                continue;
            }
            if (item instanceof String stringValue) {
                try {
                    uuidValues.add(UUID.fromString(stringValue));
                    continue;
                } catch (IllegalArgumentException exception) {
                    throw new IllegalArgumentException("Invalid list item for key: " + key, exception);
                }
            }
            throw new IllegalArgumentException("Invalid list item for key: " + key);
        }
        return uuidValues;
    }

    public List<UUID> getOptionalUuidList(String key) {
        Object value = config.get(key);
        if (value == null) {
            return List.of();
        }
        return getUuidList(key);
    }

    public Float getFloat(String key) {
        Object value = config.get(key);
        if (!(value instanceof Number numberValue)) {
            throw new IllegalArgumentException("Invalid or missing number for key: " + key);
        }
        return numberValue.floatValue();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getMap(String key) {
        Object value = config.get(key);
        if (!(value instanceof Map)) {
            throw new IllegalArgumentException(
                    "Expected a Map for key: " + key + ", but got: " +
                            (value == null ? "null" : value.getClass().getSimpleName()));
        }
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getOptionalMap(String key) {
        Object value = config.get(key);
        if (value == null) {
            return null;
        }
        if (!(value instanceof Map)) {
            throw new IllegalArgumentException(
                    "Expected a Map for key: " + key + ", but got: " +
                            value.getClass().getSimpleName());
        }
        return (Map<String, Object>) value;
    }

    public Map<String, String> getOptionalStringMap(String key) {
        Object value = config.get(key);
        if (value == null) {
            return Map.of();
        }
        if (!(value instanceof Map<?, ?> values)) {
            throw new IllegalArgumentException(
                    "Expected a Map for key: " + key + ", but got: " +
                            value.getClass().getSimpleName());
        }

        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : values.entrySet()) {
            if (!(entry.getKey() instanceof String stringKey)) {
                throw new IllegalArgumentException("Invalid map key for key: " + key);
            }
            if (!(entry.getValue() instanceof String stringValue)) {
                throw new IllegalArgumentException("Invalid map value for key: " + key);
            }
            result.put(stringKey, stringValue);
        }
        return result;
    }
}
