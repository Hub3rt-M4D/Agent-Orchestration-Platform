package com.flabs.tools_execution_service.graph.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.graph.model.ChannelSummary;
import com.flabs.tools_execution_service.graph.model.ChatSummary;
import com.flabs.tools_execution_service.graph.model.SendTeamsMessageRequest;
import com.flabs.tools_execution_service.graph.model.TeamSummary;
import com.flabs.tools_execution_service.graph.model.TeamsMessageSummary;
import com.microsoft.graph.models.BodyType;
import com.microsoft.graph.models.Chat;
import com.microsoft.graph.models.ChatMessage;
import com.microsoft.graph.models.ItemBody;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@Service
public class TeamsService {


    public List<TeamSummary> listJoinedTeams(GraphServiceClient client) {
        var response = client.me().joinedTeams().get();
        if (response == null || response.getValue() == null)
            return List.of();
        return response.getValue().stream()
                .map(t -> new TeamSummary(t.getId(), t.getDisplayName(), t.getDescription()))
                .collect(Collectors.toList());
    }

    public List<ChannelSummary> listChannels(GraphServiceClient client, String teamId) {
        var response = client.teams().byTeamId(teamId).channels().get();
        if (response == null || response.getValue() == null)
            return List.of();
        return response.getValue().stream()
                .map(c -> new ChannelSummary(c.getId(), c.getDisplayName(), c.getDescription()))
                .collect(Collectors.toList());
    }

    public TeamsMessageSummary sendChannelMessage(GraphServiceClient client, String teamId, String channelId,
            SendTeamsMessageRequest request) {
        ChatMessage sent = client.teams().byTeamId(teamId).channels().byChannelId(channelId)
                .messages().post(buildChatMessage(request));
        return toMessageSummary(sent);
    }

    public List<TeamsMessageSummary> listChannelMessages(GraphServiceClient client, String teamId, String channelId) {
        var response = client.teams().byTeamId(teamId).channels().byChannelId(channelId).messages().get();
        if (response == null || response.getValue() == null)
            return List.of();
        return response.getValue().stream().map(this::toMessageSummary).collect(Collectors.toList());
    }

    public List<ChatSummary> listChats(GraphServiceClient client) {
        var response = client.me().chats().get();
        if (response == null || response.getValue() == null)
            return List.of();
        return response.getValue().stream()
                .map(c -> new ChatSummary(c.getId(), chatTypeLabel(c), c.getTopic()))
                .collect(Collectors.toList());
    }

    public TeamsMessageSummary sendChatMessage(GraphServiceClient client, String chatId,
            SendTeamsMessageRequest request) {
        ChatMessage sent = client.chats().byChatId(chatId).messages().post(buildChatMessage(request));
        return toMessageSummary(sent);
    }

    public List<TeamsMessageSummary> listChatMessages(GraphServiceClient client, String chatId) {
        var response = client.chats().byChatId(chatId).messages().get();
        if (response == null || response.getValue() == null)
            return List.of();
        return response.getValue().stream().map(this::toMessageSummary).collect(Collectors.toList());
    }

    private ChatMessage buildChatMessage(SendTeamsMessageRequest request) {
        var msg = new ChatMessage();
        var body = new ItemBody();
        body.setContent(request.content());
        body.setContentType(request.htmlContent() ? BodyType.Html : BodyType.Text);
        msg.setBody(body);
        return msg;
    }

    private TeamsMessageSummary toMessageSummary(ChatMessage m) {
        if (m == null)
            return null;
        String from = m.getFrom() != null && m.getFrom().getUser() != null
                ? m.getFrom().getUser().getDisplayName()
                : null;
        String body = m.getBody() != null ? m.getBody().getContent() : null;
        boolean html = m.getBody() != null && BodyType.Html.equals(m.getBody().getContentType());
        String created = m.getCreatedDateTime() != null ? m.getCreatedDateTime().toString() : null;
        return new TeamsMessageSummary(m.getId(), from, body, html, created);
    }

    private String chatTypeLabel(Chat c) {
        return c.getChatType() != null ? c.getChatType().toString() : null;
    }
}
