package com.flabs.tools_execution_service.graph.model;

import java.util.List;

public record SendMailRequest(
        List<String> to,
        List<String> cc,
        List<String> bcc,
        String subject,
        String body,
        boolean htmlBody,
        boolean saveToSentItems) {
}
