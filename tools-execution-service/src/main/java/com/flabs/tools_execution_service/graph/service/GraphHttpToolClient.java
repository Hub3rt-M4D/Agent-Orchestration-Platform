package com.flabs.tools_execution_service.graph.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

import com.flabs.tools_execution_service.graph.model.ChannelSummary;
import com.flabs.tools_execution_service.graph.model.ChatSummary;
import com.flabs.tools_execution_service.graph.model.CreateEventRequest;
import com.flabs.tools_execution_service.graph.model.EventSummary;
import com.flabs.tools_execution_service.graph.model.FileSummary;
import com.flabs.tools_execution_service.graph.model.MessageSummary;
import com.flabs.tools_execution_service.graph.model.PresenceSummary;
import com.flabs.tools_execution_service.graph.model.SendMailRequest;
import com.flabs.tools_execution_service.graph.model.SendTeamsMessageRequest;
import com.flabs.tools_execution_service.graph.model.TeamSummary;
import com.flabs.tools_execution_service.graph.model.TeamsMessageSummary;
import com.flabs.tools_execution_service.graph.model.UpdateEventRequest;
import com.flabs.tools_execution_service.graph.model.UserSummary;

@Service
public class GraphHttpToolClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final String MESSAGE_SELECT = "id,subject,from,receivedDateTime,isRead,bodyPreview";
    private static final String MESSAGE_WITH_BODY_SELECT = MESSAGE_SELECT + ",body";
    private static final String USER_SELECT = "id,displayName,mail,userPrincipalName,jobTitle,department";
    private static final String EVENT_SELECT = "id,subject,start,end,location,attendees,organizer,isOnlineMeeting";

    private final RestClient restClient;

    @Autowired
    public GraphHttpToolClient(RestClient.Builder restClientBuilder) {
        this(restClientBuilder.baseUrl("https://graph.microsoft.com/v1.0").build());
    }

    GraphHttpToolClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public Object dispatch(String toolName, String token, Map<String, Object> arguments) {
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        return switch (toolName) {
            case "list_emails" -> listMessages(token, intVal(args, "top", 20), str(args, "filter"));
            case "get_email" -> getMessage(token, str(args, "id"));
            case "send_email" -> {
                sendMail(token, new SendMailRequest(
                        strList(args, "to"),
                        strList(args, "cc"),
                        strList(args, "bcc"),
                        str(args, "subject"),
                        str(args, "body"),
                        Boolean.TRUE.equals(bool(args, "html_body")),
                        bool(args, "save_to_sent_items") == null || Boolean.TRUE.equals(bool(args, "save_to_sent_items"))));
                yield Map.of("status", "sent");
            }
            case "delete_email" -> {
                delete(token, builder -> builder.path("/me/messages/{id}").build(str(args, "id")));
                yield Map.of("status", "deleted");
            }
            case "list_calendar_events" -> listEvents(token, intVal(args, "top", 20), str(args, "filter"));
            case "get_calendar_event" -> getEvent(token, str(args, "id"));
            case "create_calendar_event" -> createEvent(token, new CreateEventRequest(
                    str(args, "subject"),
                    str(args, "body"),
                    Boolean.TRUE.equals(bool(args, "html_body")),
                    str(args, "start_date_time"),
                    str(args, "end_date_time"),
                    strDefault(args, "time_zone", "UTC"),
                    strList(args, "attendee_emails"),
                    str(args, "location")));
            case "update_calendar_event" -> updateEvent(token, str(args, "id"), new UpdateEventRequest(
                    str(args, "subject"),
                    str(args, "body"),
                    Boolean.TRUE.equals(bool(args, "html_body")),
                    str(args, "start_date_time"),
                    str(args, "end_date_time"),
                    strDefault(args, "time_zone", "UTC"),
                    strList(args, "attendee_emails"),
                    str(args, "location")));
            case "delete_calendar_event" -> {
                delete(token, builder -> builder.path("/me/events/{id}").build(str(args, "id")));
                yield Map.of("status", "deleted");
            }
            case "list_teams" -> listJoinedTeams(token);
            case "list_team_channels" -> listChannels(token, str(args, "team_id"));
            case "send_channel_message" -> sendChannelMessage(token, str(args, "team_id"), str(args, "channel_id"),
                    new SendTeamsMessageRequest(str(args, "content"), Boolean.TRUE.equals(bool(args, "html_content"))));
            case "list_channel_messages" -> listChannelMessages(token, str(args, "team_id"), str(args, "channel_id"));
            case "list_chats" -> listChats(token);
            case "send_chat_message" -> sendChatMessage(token, str(args, "chat_id"),
                    new SendTeamsMessageRequest(str(args, "content"), Boolean.TRUE.equals(bool(args, "html_content"))));
            case "list_chat_messages" -> listChatMessages(token, str(args, "chat_id"));
            case "list_drive_files" -> listFiles(token, str(args, "folder_id"));
            case "get_drive_file" -> getFile(token, str(args, "id"));
            case "delete_drive_file" -> {
                delete(token, builder -> builder.path("/me/drive/items/{id}").build(str(args, "id")));
                yield Map.of("status", "deleted");
            }
            case "get_me" -> getMe(token);
            case "search_users" -> searchUsers(token, str(args, "q"));
            case "get_my_presence" -> getMyPresence(token);
            default -> throw new IllegalArgumentException("Unknown Microsoft Graph tool: " + toolName);
        };
    }

    private List<MessageSummary> listMessages(String token, int top, String filter) {
        Map<String, Object> response = get(token, builder -> {
            UriBuilder uri = builder.path("/me/messages")
                    .queryParam("$select", MESSAGE_SELECT)
                    .queryParam("$top", top)
                    .queryParam("$orderby", "receivedDateTime desc");
            if (filter != null && !filter.isBlank()) {
                uri.queryParam("$filter", filter);
            }
            return uri.build();
        });
        return values(response).stream().map(item -> toMessageSummary(item, false)).toList();
    }

    private MessageSummary getMessage(String token, String messageId) {
        Map<String, Object> response = get(token, builder -> builder.path("/me/messages/{id}")
                .queryParam("$select", MESSAGE_WITH_BODY_SELECT)
                .build(messageId));
        return toMessageSummary(response, true);
    }

    private void sendMail(String token, SendMailRequest request) {
        Map<String, Object> message = new LinkedHashMap<>();
        putIfPresent(message, "subject", request.subject());
        message.put("body", itemBody(request.body(), request.htmlBody()));
        message.put("toRecipients", recipients(request.to()));
        if (request.cc() != null) {
            message.put("ccRecipients", recipients(request.cc()));
        }
        if (request.bcc() != null) {
            message.put("bccRecipients", recipients(request.bcc()));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", message);
        body.put("saveToSentItems", request.saveToSentItems());
        postNoBody(token, builder -> builder.path("/me/sendMail").build(), body);
    }

    private List<EventSummary> listEvents(String token, int top, String filter) {
        Map<String, Object> response = get(token, builder -> {
            UriBuilder uri = builder.path("/me/events")
                    .queryParam("$select", EVENT_SELECT)
                    .queryParam("$top", top)
                    .queryParam("$orderby", "start/dateTime asc");
            if (filter != null && !filter.isBlank()) {
                uri.queryParam("$filter", filter);
            }
            return uri.build();
        });
        return values(response).stream().map(this::toEventSummary).toList();
    }

    private EventSummary getEvent(String token, String eventId) {
        return toEventSummary(get(token, builder -> builder.path("/me/events/{id}").build(eventId)));
    }

    private EventSummary createEvent(String token, CreateEventRequest request) {
        return toEventSummary(post(token, builder -> builder.path("/me/events").build(), eventBody(request)));
    }

    private EventSummary updateEvent(String token, String eventId, UpdateEventRequest request) {
        return toEventSummary(patch(token, builder -> builder.path("/me/events/{id}").build(eventId),
                eventPatchBody(request)));
    }

    private List<TeamSummary> listJoinedTeams(String token) {
        return values(get(token, builder -> builder.path("/me/joinedTeams").build()))
                .stream()
                .map(item -> new TeamSummary(str(item, "id"), str(item, "displayName"), str(item, "description")))
                .toList();
    }

    private List<ChannelSummary> listChannels(String token, String teamId) {
        return values(get(token, builder -> builder.path("/teams/{teamId}/channels").build(teamId)))
                .stream()
                .map(item -> new ChannelSummary(str(item, "id"), str(item, "displayName"), str(item, "description")))
                .toList();
    }

    private TeamsMessageSummary sendChannelMessage(
            String token,
            String teamId,
            String channelId,
            SendTeamsMessageRequest request) {
        return toTeamsMessageSummary(post(
                token,
                builder -> builder.path("/teams/{teamId}/channels/{channelId}/messages").build(teamId, channelId),
                teamsMessageBody(request)));
    }

    private List<TeamsMessageSummary> listChannelMessages(String token, String teamId, String channelId) {
        return values(get(token, builder -> builder
                .path("/teams/{teamId}/channels/{channelId}/messages")
                .build(teamId, channelId)))
                .stream()
                .map(this::toTeamsMessageSummary)
                .toList();
    }

    private List<ChatSummary> listChats(String token) {
        return values(get(token, builder -> builder.path("/me/chats").build()))
                .stream()
                .map(item -> new ChatSummary(str(item, "id"), str(item, "chatType"), str(item, "topic")))
                .toList();
    }

    private TeamsMessageSummary sendChatMessage(String token, String chatId, SendTeamsMessageRequest request) {
        return toTeamsMessageSummary(post(
                token,
                builder -> builder.path("/chats/{chatId}/messages").build(chatId),
                teamsMessageBody(request)));
    }

    private List<TeamsMessageSummary> listChatMessages(String token, String chatId) {
        return values(get(token, builder -> builder.path("/chats/{chatId}/messages").build(chatId)))
                .stream()
                .map(this::toTeamsMessageSummary)
                .toList();
    }

    private List<FileSummary> listFiles(String token, String folderId) {
        Map<String, Object> response = folderId == null || folderId.isBlank()
                ? get(token, builder -> builder.path("/me/drive/root/children").build())
                : get(token, builder -> builder.path("/me/drive/items/{id}/children").build(folderId));
        return values(response).stream().map(this::toFileSummary).toList();
    }

    private FileSummary getFile(String token, String itemId) {
        return toFileSummary(get(token, builder -> builder.path("/me/drive/items/{id}").build(itemId)));
    }

    private UserSummary getMe(String token) {
        return toUserSummary(get(token, builder -> builder.path("/me")
                .queryParam("$select", USER_SELECT)
                .build()));
    }

    private List<UserSummary> searchUsers(String token, String query) {
        return values(get(token, builder -> builder.path("/users")
                .queryParam("$search", "\"displayName:" + (query == null ? "" : query) + "\"")
                .queryParam("$select", USER_SELECT)
                .queryParam("$count", true)
                .build(), Map.of("ConsistencyLevel", "eventual")))
                .stream()
                .map(this::toUserSummary)
                .toList();
    }

    private PresenceSummary getMyPresence(String token) {
        return toPresenceSummary(get(token, builder -> builder.path("/me/presence").build()));
    }

    private Map<String, Object> get(String token, Function<UriBuilder, URI> uriFunction) {
        return get(token, uriFunction, Map.of());
    }

    private Map<String, Object> get(
            String token,
            Function<UriBuilder, URI> uriFunction,
            Map<String, String> extraHeaders) {
        return restClient.get()
                .uri(uriFunction)
                .headers(headers -> {
                    headers.setBearerAuth(token);
                    extraHeaders.forEach(headers::set);
                })
                .retrieve()
                .body(MAP_TYPE);
    }

    private Map<String, Object> post(String token, Function<UriBuilder, URI> uriFunction, Object body) {
        return restClient.post()
                .uri(uriFunction)
                .headers(headers -> headers.setBearerAuth(token))
                .body(body)
                .retrieve()
                .body(MAP_TYPE);
    }

    private void postNoBody(String token, Function<UriBuilder, URI> uriFunction, Object body) {
        restClient.post()
                .uri(uriFunction)
                .headers(headers -> headers.setBearerAuth(token))
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private Map<String, Object> patch(String token, Function<UriBuilder, URI> uriFunction, Object body) {
        return restClient.patch()
                .uri(uriFunction)
                .headers(headers -> headers.setBearerAuth(token))
                .body(body)
                .retrieve()
                .body(MAP_TYPE);
    }

    private void delete(String token, Function<UriBuilder, URI> uriFunction) {
        restClient.delete()
                .uri(uriFunction)
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .toBodilessEntity();
    }

    private Map<String, Object> eventBody(CreateEventRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfPresent(body, "subject", request.subject());
        body.put("body", itemBody(request.bodyContent(), request.htmlBody()));
        body.put("start", dateTime(request.startDateTime(), request.timeZone()));
        body.put("end", dateTime(request.endDateTime(), request.timeZone()));
        if (request.location() != null) {
            body.put("location", Map.of("displayName", request.location()));
        }
        if (request.attendeeEmails() != null) {
            body.put("attendees", attendees(request.attendeeEmails()));
        }
        return body;
    }

    private Map<String, Object> eventPatchBody(UpdateEventRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        putIfPresent(body, "subject", request.subject());
        if (request.bodyContent() != null) {
            body.put("body", itemBody(request.bodyContent(), request.htmlBody()));
        }
        if (request.startDateTime() != null) {
            body.put("start", dateTime(request.startDateTime(), request.timeZone()));
        }
        if (request.endDateTime() != null) {
            body.put("end", dateTime(request.endDateTime(), request.timeZone()));
        }
        if (request.location() != null) {
            body.put("location", Map.of("displayName", request.location()));
        }
        if (request.attendeeEmails() != null) {
            body.put("attendees", attendees(request.attendeeEmails()));
        }
        return body;
    }

    private Map<String, Object> teamsMessageBody(SendTeamsMessageRequest request) {
        return Map.of("body", itemBody(request.content(), request.htmlContent()));
    }

    private Map<String, Object> itemBody(String content, boolean html) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contentType", html ? "html" : "text");
        putIfPresent(body, "content", content);
        return body;
    }

    private Map<String, Object> dateTime(String dateTime, String timeZone) {
        Map<String, Object> value = new LinkedHashMap<>();
        putIfPresent(value, "dateTime", dateTime);
        value.put("timeZone", timeZone == null || timeZone.isBlank() ? "UTC" : timeZone);
        return value;
    }

    private List<Map<String, Object>> recipients(List<String> emails) {
        if (emails == null) {
            return List.of();
        }
        return emails.stream()
                .filter(email -> email != null && !email.isBlank())
                .map(email -> Map.<String, Object>of("emailAddress", Map.of("address", email)))
                .toList();
    }

    private List<Map<String, Object>> attendees(List<String> emails) {
        if (emails == null) {
            return List.of();
        }
        return emails.stream()
                .filter(email -> email != null && !email.isBlank())
                .map(email -> Map.<String, Object>of(
                        "type", "required",
                        "emailAddress", Map.of("address", email)))
                .toList();
    }

    private MessageSummary toMessageSummary(Map<String, Object> message, boolean includeBody) {
        if (message == null) {
            return null;
        }
        String from = str(map(map(message, "from"), "emailAddress"), "address");
        String bodyContent = includeBody ? str(map(message, "body"), "content") : null;
        return new MessageSummary(
                str(message, "id"),
                str(message, "subject"),
                from,
                str(message, "receivedDateTime"),
                Boolean.TRUE.equals(bool(message, "isRead")),
                str(message, "bodyPreview"),
                bodyContent);
    }

    private EventSummary toEventSummary(Map<String, Object> event) {
        if (event == null) {
            return null;
        }
        Map<String, Object> start = map(event, "start");
        Map<String, Object> end = map(event, "end");
        List<String> attendees = valuesList(event, "attendees").stream()
                .map(item -> str(map(item, "emailAddress"), "address"))
                .filter(value -> value != null && !value.isBlank())
                .toList();
        return new EventSummary(
                str(event, "id"),
                str(event, "subject"),
                str(start, "dateTime"),
                str(end, "dateTime"),
                str(start, "timeZone"),
                str(map(event, "location"), "displayName"),
                attendees,
                str(map(map(event, "organizer"), "emailAddress"), "address"),
                Boolean.TRUE.equals(bool(event, "isOnlineMeeting")));
    }

    private FileSummary toFileSummary(Map<String, Object> item) {
        if (item == null) {
            return null;
        }
        return new FileSummary(
                str(item, "id"),
                str(item, "name"),
                longVal(item, "size"),
                str(item, "webUrl"),
                map(item, "folder") != null,
                str(item, "@microsoft.graph.downloadUrl"));
    }

    private TeamsMessageSummary toTeamsMessageSummary(Map<String, Object> message) {
        if (message == null) {
            return null;
        }
        Map<String, Object> body = map(message, "body");
        return new TeamsMessageSummary(
                str(message, "id"),
                str(map(map(message, "from"), "user"), "displayName"),
                str(body, "content"),
                "html".equalsIgnoreCase(str(body, "contentType")),
                str(message, "createdDateTime"));
    }

    private UserSummary toUserSummary(Map<String, Object> user) {
        if (user == null) {
            return null;
        }
        String email = str(user, "mail") != null ? str(user, "mail") : str(user, "userPrincipalName");
        return new UserSummary(
                str(user, "id"),
                str(user, "displayName"),
                email,
                str(user, "jobTitle"),
                str(user, "department"));
    }

    private PresenceSummary toPresenceSummary(Map<String, Object> presence) {
        if (presence == null) {
            return null;
        }
        return new PresenceSummary(
                str(presence, "id"),
                str(presence, "availability"),
                str(presence, "activity"));
    }

    private List<Map<String, Object>> values(Map<String, Object> response) {
        return valuesList(response, "value");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> valuesList(Map<String, Object> source, String key) {
        Object value = source == null ? null : source.get(key);
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<Map<String, Object>> mapped = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> itemMap) {
                mapped.add((Map<String, Object>) itemMap);
            }
        }
        return mapped;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Map<String, Object> source, String key) {
        Object value = source == null ? null : source.get(key);
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : null;
    }

    private void putIfPresent(Map<String, Object> target, String key, Object value) {
        if (value != null) {
            target.put(key, value);
        }
    }

    private String str(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        return value != null ? String.valueOf(value) : null;
    }

    private String strDefault(Map<String, Object> args, String key, String defaultValue) {
        String value = str(args, key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    private Long longVal(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private int intVal(Map<String, Object> args, String key, int defaultValue) {
        Object value = args == null ? null : args.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private Boolean bool(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value instanceof Boolean b) {
            return b;
        }
        return value != null ? Boolean.parseBoolean(String.valueOf(value)) : null;
    }

    private List<String> strList(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        if (value instanceof String text && !text.isBlank()) {
            return List.of(text);
        }
        return null;
    }
}
