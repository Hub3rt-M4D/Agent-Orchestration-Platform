package com.flabs.tools_execution_service.graph.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.graph.model.CreateEventRequest;
import com.flabs.tools_execution_service.graph.model.EventSummary;
import com.flabs.tools_execution_service.graph.model.UpdateEventRequest;
import com.flabs.tools_execution_service.graph.service.CalendarService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@RestController
@RequestMapping("/graph/calendar")
public class CalendarController {

    private final CalendarService calendarService;
    private final GraphServiceClient graphServiceClient;

    public CalendarController(CalendarService calendarService, GraphServiceClient graphServiceClient) {
        this.calendarService = calendarService;
        this.graphServiceClient = graphServiceClient;
    }

    @GetMapping("/events")
    public ResponseEntity<List<EventSummary>> listEvents(
            @RequestParam(defaultValue = "20") int top,
            @RequestParam(required = false) String filter) {
        return ResponseEntity.ok(calendarService.listEvents(graphServiceClient, top, filter));
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<EventSummary> getEvent(@PathVariable String id) {
        return ResponseEntity.ok(calendarService.getEvent(graphServiceClient, id));
    }

    @PostMapping("/events")
    public ResponseEntity<EventSummary> createEvent(@RequestBody CreateEventRequest request) {
        return ResponseEntity.ok(calendarService.createEvent(graphServiceClient, request));
    }

    @PatchMapping("/events/{id}")
    public ResponseEntity<EventSummary> updateEvent(
            @PathVariable String id,
            @RequestBody UpdateEventRequest request) {
        return ResponseEntity.ok(calendarService.updateEvent(graphServiceClient, id, request));
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable String id) {
        calendarService.deleteEvent(graphServiceClient, id);
        return ResponseEntity.noContent().build();
    }
}
