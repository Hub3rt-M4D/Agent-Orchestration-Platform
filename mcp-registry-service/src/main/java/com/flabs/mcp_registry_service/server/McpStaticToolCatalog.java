package com.flabs.mcp_registry_service.server;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class McpStaticToolCatalog {

    private static final List<McpToolResponse> MICROSOFT_GRAPH_TOOLS = List.of(
            tool("list_emails", "Lista correos de Microsoft Graph.",
                    schema(props(
                            field("top", "number", "Maximo de correos."),
                            field("filter", "string", "Filtro OData opcional.")),
                            List.of())),
            tool("get_email", "Obtiene un correo por ID.",
                    schema(props(field("id", "string", "ID del correo.")), List.of("id"))),
            tool("send_email", "Envia un correo.",
                    schema(props(
                            field("to", "array", "Destinatarios."),
                            field("cc", "array", "Copias."),
                            field("bcc", "array", "Copias ocultas."),
                            field("subject", "string", "Asunto."),
                            field("body", "string", "Contenido."),
                            field("html_body", "boolean", "Indica si el cuerpo es HTML."),
                            field("save_to_sent_items", "boolean", "Guardar en enviados.")),
                            List.of("to", "subject", "body"))),
            tool("delete_email", "Elimina un correo por ID.",
                    schema(props(field("id", "string", "ID del correo.")), List.of("id"))),
            tool("list_calendar_events", "Lista eventos de calendario.",
                    schema(props(
                            field("top", "number", "Maximo de eventos."),
                            field("filter", "string", "Filtro OData opcional.")),
                            List.of())),
            tool("get_calendar_event", "Obtiene un evento de calendario.",
                    schema(props(field("id", "string", "ID del evento.")), List.of("id"))),
            tool("create_calendar_event", "Crea un evento de calendario.",
                    schema(props(
                            field("subject", "string", "Asunto."),
                            field("body", "string", "Contenido."),
                            field("html_body", "boolean", "Indica si el cuerpo es HTML."),
                            field("start_date_time", "string", "Inicio ISO-8601."),
                            field("end_date_time", "string", "Fin ISO-8601."),
                            field("time_zone", "string", "Zona horaria."),
                            field("attendee_emails", "array", "Correos de asistentes."),
                            field("location", "string", "Ubicacion.")),
                            List.of("subject", "start_date_time", "end_date_time"))),
            tool("update_calendar_event", "Actualiza un evento de calendario.",
                    schema(props(
                            field("id", "string", "ID del evento."),
                            field("subject", "string", "Asunto."),
                            field("body", "string", "Contenido."),
                            field("html_body", "boolean", "Indica si el cuerpo es HTML."),
                            field("start_date_time", "string", "Inicio ISO-8601."),
                            field("end_date_time", "string", "Fin ISO-8601."),
                            field("time_zone", "string", "Zona horaria."),
                            field("attendee_emails", "array", "Correos de asistentes."),
                            field("location", "string", "Ubicacion.")),
                            List.of("id"))),
            tool("delete_calendar_event", "Elimina un evento de calendario.",
                    schema(props(field("id", "string", "ID del evento.")), List.of("id"))),
            tool("list_teams", "Lista equipos de Teams.", schema(Map.of(), List.of())),
            tool("list_team_channels", "Lista canales de un equipo.",
                    schema(props(field("team_id", "string", "ID del equipo.")), List.of("team_id"))),
            tool("send_channel_message", "Envia un mensaje a un canal.",
                    schema(props(
                            field("team_id", "string", "ID del equipo."),
                            field("channel_id", "string", "ID del canal."),
                            field("content", "string", "Mensaje."),
                            field("html_content", "boolean", "Indica si el mensaje es HTML.")),
                            List.of("team_id", "channel_id", "content"))),
            tool("list_channel_messages", "Lista mensajes de un canal.",
                    schema(props(
                            field("team_id", "string", "ID del equipo."),
                            field("channel_id", "string", "ID del canal.")),
                            List.of("team_id", "channel_id"))),
            tool("list_chats", "Lista chats del usuario.", schema(Map.of(), List.of())),
            tool("send_chat_message", "Envia un mensaje a un chat.",
                    schema(props(
                            field("chat_id", "string", "ID del chat."),
                            field("content", "string", "Mensaje."),
                            field("html_content", "boolean", "Indica si el mensaje es HTML.")),
                            List.of("chat_id", "content"))),
            tool("list_chat_messages", "Lista mensajes de un chat.",
                    schema(props(field("chat_id", "string", "ID del chat.")), List.of("chat_id"))),
            tool("list_drive_files", "Lista archivos de OneDrive.",
                    schema(props(field("folder_id", "string", "Carpeta opcional.")), List.of())),
            tool("get_drive_file", "Obtiene un archivo de OneDrive.",
                    schema(props(field("id", "string", "ID del archivo.")), List.of("id"))),
            tool("delete_drive_file", "Elimina un archivo de OneDrive.",
                    schema(props(field("id", "string", "ID del archivo.")), List.of("id"))),
            tool("get_me", "Obtiene el usuario autenticado.", schema(Map.of(), List.of())),
            tool("search_users", "Busca usuarios.",
                    schema(props(field("q", "string", "Texto de busqueda.")), List.of("q"))),
            tool("get_my_presence", "Obtiene la presencia del usuario autenticado.", schema(Map.of(), List.of()))
    );

    private McpStaticToolCatalog() {
    }

    static List<McpToolResponse> microsoftGraphTools() {
        return MICROSOFT_GRAPH_TOOLS;
    }

    static boolean isMicrosoftGraphServer(McpServerEntity server) {
        String name = lower(server.getName());
        String url = lower(server.getUrl());
        return name.contains("microsoft graph")
                || name.equals("graph")
                || url.contains("graph.microsoft.com")
                || url.contains("mcp.svc.cloud.microsoft");
    }

    static boolean isMicrosoftGraphTool(String toolName) {
        return MICROSOFT_GRAPH_TOOLS.stream().anyMatch(tool -> tool.name().equals(toolName));
    }

    private static McpToolResponse tool(
            String name,
            String description,
            McpToolResponse.InputSchema inputSchema) {
        return new McpToolResponse(name, description, inputSchema);
    }

    private static McpToolResponse.InputSchema schema(Map<String, Object> properties, List<String> required) {
        return new McpToolResponse.InputSchema("object", properties, required);
    }

    @SafeVarargs
    private static Map<String, Object> props(Map.Entry<String, Object>... entries) {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : entries) {
            properties.put(entry.getKey(), entry.getValue());
        }
        return properties;
    }

    private static Map.Entry<String, Object> field(String name, String type, String description) {
        return Map.entry(name, Map.of("type", type, "description", description));
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase();
    }
}
