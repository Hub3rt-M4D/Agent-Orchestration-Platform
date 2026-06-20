package com.flabs.tools_execution_service.graph.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.graph.model.ChannelSummary;
import com.flabs.tools_execution_service.graph.model.ChatSummary;
import com.flabs.tools_execution_service.graph.model.SendTeamsMessageRequest;
import com.flabs.tools_execution_service.graph.model.TeamSummary;
import com.flabs.tools_execution_service.graph.model.TeamsMessageSummary;
import com.flabs.tools_execution_service.graph.service.TeamsService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@RestController
@RequestMapping("/graph/teams")
public class TeamsController {

    private final TeamsService teamsService;
    private final GraphServiceClient graphServiceClient;

    public TeamsController(TeamsService teamsService, GraphServiceClient graphServiceClient) {
        this.teamsService = teamsService;
        this.graphServiceClient = graphServiceClient;
    }

    @GetMapping
    public ResponseEntity<List<TeamSummary>> listTeams() {
        return ResponseEntity.ok(teamsService.listJoinedTeams(graphServiceClient));
    }

    @GetMapping("/{teamId}/channels")
    public ResponseEntity<List<ChannelSummary>> listChannels(@PathVariable String teamId) {
        return ResponseEntity.ok(teamsService.listChannels(graphServiceClient, teamId));
    }

    @PostMapping("/{teamId}/channels/{channelId}/messages")
    public ResponseEntity<TeamsMessageSummary> sendChannelMessage(
            @PathVariable String teamId,
            @PathVariable String channelId,
            @RequestBody SendTeamsMessageRequest request) {
        return ResponseEntity.ok(teamsService.sendChannelMessage(graphServiceClient, teamId, channelId, request));
    }

    @GetMapping("/{teamId}/channels/{channelId}/messages")
    public ResponseEntity<List<TeamsMessageSummary>> listChannelMessages(
            @PathVariable String teamId,
            @PathVariable String channelId) {
        return ResponseEntity.ok(teamsService.listChannelMessages(graphServiceClient, teamId, channelId));
    }

    @GetMapping("/chats")
    public ResponseEntity<List<ChatSummary>> listChats() {
        return ResponseEntity.ok(teamsService.listChats(graphServiceClient));
    }

    @PostMapping("/chats/{chatId}/messages")
    public ResponseEntity<TeamsMessageSummary> sendChatMessage(
            @PathVariable String chatId,
            @RequestBody SendTeamsMessageRequest request) {
        return ResponseEntity.ok(teamsService.sendChatMessage(graphServiceClient, chatId, request));
    }

    @GetMapping("/chats/{chatId}/messages")
    public ResponseEntity<List<TeamsMessageSummary>> listChatMessages(@PathVariable String chatId) {
        return ResponseEntity.ok(teamsService.listChatMessages(graphServiceClient, chatId));
    }
}
