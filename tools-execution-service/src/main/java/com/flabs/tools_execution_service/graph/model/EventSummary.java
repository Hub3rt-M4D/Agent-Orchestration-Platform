package com.flabs.tools_execution_service.graph.model;

import java.util.List;

public record EventSummary(
        String id,
        String subject,
        String start,
        String end,
        String timeZone,
        String location,
        List<String> attendees,
        String organizer,
        boolean isOnlineMeeting) {
}
