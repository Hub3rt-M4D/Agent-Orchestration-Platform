package com.flabs.mcp_registry_service.server;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JsonStringListConverter")
class JsonStringListConverterTest {

    private final JsonStringListConverter converter = new JsonStringListConverter();

    @Nested
    @DisplayName("convertToDatabaseColumn")
    class ToDatabase {

        @Test
        @DisplayName("TC-JC-001: null list returns null")
        void nullList() {
            assertThat(converter.convertToDatabaseColumn(null)).isNull();
        }

        @Test
        @DisplayName("TC-JC-002: empty list returns null")
        void emptyList() {
            assertThat(converter.convertToDatabaseColumn(List.of())).isNull();
        }

        @Test
        @DisplayName("TC-JC-003: list serializes to JSON array")
        void normalList() {
            assertThat(converter.convertToDatabaseColumn(List.of("--yes", "--silent")))
                    .isEqualTo("[\"--yes\",\"--silent\"]");
        }
    }

    @Nested
    @DisplayName("convertToEntityAttribute")
    class ToEntity {

        @Test
        @DisplayName("TC-JC-004: null JSON returns empty list")
        void nullJson() {
            assertThat(converter.convertToEntityAttribute(null)).isEmpty();
        }

        @Test
        @DisplayName("TC-JC-005: blank JSON returns empty list")
        void blankJson() {
            assertThat(converter.convertToEntityAttribute("   ")).isEmpty();
        }

        @Test
        @DisplayName("TC-JC-006: valid JSON array deserializes to list")
        void validJson() {
            assertThat(converter.convertToEntityAttribute("[\"--yes\",\"--silent\"]"))
                    .containsExactly("--yes", "--silent");
        }

        @Test
        @DisplayName("TC-JC-007: round-trip preserves all elements")
        void roundTrip() {
            List<String> original = List.of("node", "--experimental-vm-modules", "server.js");
            String json = converter.convertToDatabaseColumn(original);
            assertThat(converter.convertToEntityAttribute(json)).isEqualTo(original);
        }
    }
}
