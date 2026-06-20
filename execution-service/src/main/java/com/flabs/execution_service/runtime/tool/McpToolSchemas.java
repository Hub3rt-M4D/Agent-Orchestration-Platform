package com.flabs.execution_service.runtime.tool;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class McpToolSchemas {

    private McpToolSchemas() {
    }

    static Map<String, Object> schemaFor(String toolName, Map<String, Object> discoveredSchema) {
        if (hasUsableProperties(discoveredSchema)) {
            return discoveredSchema;
        }
        return switch (toolName) {
            case "search_repositories" -> objectSchema(
                    Map.of("search", stringProperty("Termino de busqueda para encontrar proyectos en GitLab.")),
                    List.of("search"));
            case "get_file_contents" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "file_path", stringProperty("Ruta del archivo dentro del repositorio."),
                            "ref", stringProperty("Branch, tag o commit SHA. Opcional.")),
                    List.of("project_id", "file_path"));
            case "create_issue" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "title", stringProperty("Titulo del issue."),
                            "description", stringProperty("Descripcion del issue. Opcional.")),
                    List.of("project_id", "title"));
            case "create_branch" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "branch", stringProperty("Nombre de la branch a crear."),
                            "ref", stringProperty("Branch, tag o commit SHA base.")),
                    List.of("project_id", "branch", "ref"));
            case "create_repository" -> objectSchema(
                    orderedProperties(
                            "name", stringProperty("Nombre del nuevo repositorio."),
                            "description", stringProperty("Descripcion del repositorio. Opcional."),
                            "visibility", enumProperty("Visibilidad del repositorio.", List.of("private", "internal", "public"))),
                    List.of("name"));
            case "create_merge_request" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "source_branch", stringProperty("Branch origen del merge request."),
                            "target_branch", stringProperty("Branch destino del merge request."),
                            "title", stringProperty("Titulo del merge request."),
                            "description", stringProperty("Descripcion del merge request. Opcional.")),
                    List.of("project_id", "source_branch", "target_branch", "title"));
            case "fork_repository" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "namespace", stringProperty("Namespace destino del fork. Opcional.")),
                    List.of("project_id"));
            case "create_or_update_file" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "file_path", stringProperty("Ruta del archivo dentro del repositorio."),
                            "content", stringProperty("Contenido completo que se escribira en el archivo."),
                            "commit_message", stringProperty("Mensaje del commit."),
                            "branch", stringProperty("Branch donde se escribira el archivo. Opcional.")),
                    List.of("project_id", "file_path", "content", "commit_message"));
            case "push_files" -> objectSchema(
                    orderedProperties(
                            "project_id", stringProperty("ID numerico o path con namespace del proyecto GitLab."),
                            "branch", stringProperty("Branch donde se aplicaran los cambios."),
                            "commit_message", stringProperty("Mensaje del commit."),
                            "files", arrayProperty("Archivos a crear o actualizar.")),
                    List.of("project_id", "branch", "commit_message", "files"));
            default -> objectSchema(Map.of(), List.of());
        };
    }

    private static boolean hasUsableProperties(Map<String, Object> schema) {
        if (schema == null || schema.isEmpty()) {
            return false;
        }
        Object properties = schema.get("properties");
        return properties instanceof Map<?, ?> map && !map.isEmpty();
    }

    private static Map<String, Object> objectSchema(Map<String, Object> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required);
        return schema;
    }

    private static Map<String, Object> stringProperty(String description) {
        return Map.of("type", "string", "description", description);
    }

    private static Map<String, Object> enumProperty(String description, List<String> values) {
        return Map.of("type", "string", "description", description, "enum", values);
    }

    private static Map<String, Object> arrayProperty(String description) {
        return Map.of(
                "type", "array",
                "description", description,
                "items", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "file_path", stringProperty("Ruta del archivo."),
                                "content", stringProperty("Contenido del archivo.")),
                        "required", List.of("file_path", "content")));
    }

    private static Map<String, Object> orderedProperties(Object... entries) {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (int i = 0; i < entries.length; i += 2) {
            properties.put((String) entries[i], entries[i + 1]);
        }
        return properties;
    }
}
