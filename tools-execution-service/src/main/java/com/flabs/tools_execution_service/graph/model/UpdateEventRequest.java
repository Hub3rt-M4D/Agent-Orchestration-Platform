package com.flabs.tools_execution_service.graph.model;

import java.util.List;

public record UpdateEventRequest(
        String subject,
        String bodyContent,
        boolean htmlBody,
        String startDateTime,
        String endDateTime,
        String timeZone,
        List<String> attendeeEmails,
        String location) {
}
