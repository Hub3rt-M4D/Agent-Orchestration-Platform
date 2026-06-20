package com.flabs.tools_execution_service.graph.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.graph.model.PresenceSummary;
import com.flabs.tools_execution_service.graph.model.UserSummary;
import com.flabs.tools_execution_service.graph.service.UserService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@RestController
@RequestMapping("/graph/users")
public class UserController {

    private final UserService userService;
    private final GraphServiceClient graphServiceClient;

    public UserController(UserService userService, GraphServiceClient graphServiceClient) {
        this.userService = userService;
        this.graphServiceClient = graphServiceClient;
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummary> getMe() {
        return ResponseEntity.ok(userService.getMe(graphServiceClient));
    }

    @GetMapping("/search")
    public ResponseEntity<List<UserSummary>> searchUsers(@RequestParam String q) {
        return ResponseEntity.ok(userService.searchUsers(graphServiceClient, q));
    }

    @GetMapping("/me/presence")
    public ResponseEntity<PresenceSummary> getMyPresence() {
        return ResponseEntity.ok(userService.getMyPresence(graphServiceClient));
    }

    @GetMapping("/{userId}/presence")
    public ResponseEntity<PresenceSummary> getPresence(@PathVariable String userId) {
        return ResponseEntity.ok(userService.getPresence(graphServiceClient, userId));
    }
}
