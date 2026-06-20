package com.flabs.tools_execution_service.graph.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.graph.model.ForwardMailRequest;
import com.flabs.tools_execution_service.graph.model.MessageSummary;
import com.flabs.tools_execution_service.graph.model.ReplyMailRequest;
import com.flabs.tools_execution_service.graph.model.SendMailRequest;
import com.flabs.tools_execution_service.graph.service.MailService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@RestController
@RequestMapping("/graph/mail")
public class MailController {

    private final MailService mailService;
    private final GraphServiceClient graphServiceClient;

    public MailController(MailService mailService, GraphServiceClient graphServiceClient) {
        this.mailService = mailService;
        this.graphServiceClient = graphServiceClient;
    }

    @GetMapping("/messages")
    public ResponseEntity<List<MessageSummary>> listMessages(
            @RequestParam(defaultValue = "20") int top,
            @RequestParam(required = false) String filter) {
        return ResponseEntity.ok(mailService.listMessages(graphServiceClient, top, filter));
    }

    @GetMapping("/messages/{id}")
    public ResponseEntity<MessageSummary> getMessage(@PathVariable String id) {
        return ResponseEntity.ok(mailService.getMessage(graphServiceClient, id));
    }

    @PostMapping("/send")
    public ResponseEntity<Void> sendMail(@RequestBody SendMailRequest request) {
        mailService.sendMail(graphServiceClient, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/messages/{id}/reply")
    public ResponseEntity<Void> replyToMail(
            @PathVariable String id,
            @RequestBody ReplyMailRequest request) {
        mailService.replyToMail(graphServiceClient, id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/messages/{id}/forward")
    public ResponseEntity<Void> forwardMail(
            @PathVariable String id,
            @RequestBody ForwardMailRequest request) {
        mailService.forwardMail(graphServiceClient, id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/messages/{id}")
    public ResponseEntity<Void> deleteMail(@PathVariable String id) {
        mailService.deleteMail(graphServiceClient, id);
        return ResponseEntity.noContent().build();
    }
}
