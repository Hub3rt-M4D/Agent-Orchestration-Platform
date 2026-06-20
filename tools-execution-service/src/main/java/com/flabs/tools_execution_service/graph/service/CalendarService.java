package com.flabs.tools_execution_service.graph.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.graph.model.CreateEventRequest;
import com.flabs.tools_execution_service.graph.model.EventSummary;
import com.flabs.tools_execution_service.graph.model.UpdateEventRequest;
import com.microsoft.graph.models.Attendee;
import com.microsoft.graph.models.AttendeeType;
import com.microsoft.graph.models.BodyType;
import com.microsoft.graph.models.DateTimeTimeZone;
import com.microsoft.graph.models.EmailAddress;
import com.microsoft.graph.models.Event;
import com.microsoft.graph.models.ItemBody;
import com.microsoft.graph.models.Location;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@Service
public class CalendarService {


    public List<EventSummary> listEvents(GraphServiceClient client, int top, String filter) {
        var response = client.me().events().get(config -> {
            config.queryParameters.top = top;
            config.queryParameters.select = new String[]{"id", "subject", "start", "end", "location", "attendees", "organizer", "isOnlineMeeting"};
            config.queryParameters.orderby = new String[]{"start/dateTime asc"};
            if (filter != null && !filter.isBlank()) {
                config.queryParameters.filter = filter;
            }
        });
        if (response == null || response.getValue() == null) return List.of();
        return response.getValue().stream().map(this::toSummary).collect(Collectors.toList());
    }

    public EventSummary getEvent(GraphServiceClient client, String eventId) {
        return toSummary(client.me().events().byEventId(eventId).get());
    }

    public EventSummary createEvent(GraphServiceClient client, CreateEventRequest request) {
        return toSummary(client.me().events().post(buildEvent(request)));
    }

    public EventSummary updateEvent(GraphServiceClient client, String eventId, UpdateEventRequest request) {
        var patch = new Event();
        String tz = request.timeZone() != null ? request.timeZone() : "UTC";

        if (request.subject() != null) patch.setSubject(request.subject());
        if (request.bodyContent() != null) {
            var body = new ItemBody();
            body.setContent(request.bodyContent());
            body.setContentType(request.htmlBody() ? BodyType.Html : BodyType.Text);
            patch.setBody(body);
        }
        if (request.startDateTime() != null) patch.setStart(dateTimeZone(request.startDateTime(), tz));
        if (request.endDateTime() != null) patch.setEnd(dateTimeZone(request.endDateTime(), tz));
        if (request.location() != null) {
            var loc = new Location();
            loc.setDisplayName(request.location());
            patch.setLocation(loc);
        }
        if (request.attendeeEmails() != null) patch.setAttendees(toAttendees(request.attendeeEmails()));

        return toSummary(client.me().events().byEventId(eventId).patch(patch));
    }

    public void deleteEvent(GraphServiceClient client, String eventId) {
        client.me().events().byEventId(eventId).delete();
    }

    private Event buildEvent(CreateEventRequest r) {
        String tz = r.timeZone() != null ? r.timeZone() : "UTC";
        var event = new Event();
        event.setSubject(r.subject());

        var body = new ItemBody();
        body.setContent(r.bodyContent());
        body.setContentType(r.htmlBody() ? BodyType.Html : BodyType.Text);
        event.setBody(body);

        event.setStart(dateTimeZone(r.startDateTime(), tz));
        event.setEnd(dateTimeZone(r.endDateTime(), tz));

        if (r.location() != null) {
            var loc = new Location();
            loc.setDisplayName(r.location());
            event.setLocation(loc);
        }
        if (r.attendeeEmails() != null) event.setAttendees(toAttendees(r.attendeeEmails()));
        return event;
    }

    private DateTimeTimeZone dateTimeZone(String dateTime, String timeZone) {
        var dtz = new DateTimeTimeZone();
        dtz.setDateTime(dateTime);
        dtz.setTimeZone(timeZone);
        return dtz;
    }

    private List<Attendee> toAttendees(List<String> emails) {
        return emails.stream().map(email -> {
            var a = new Attendee();
            var ea = new EmailAddress();
            ea.setAddress(email);
            a.setEmailAddress(ea);
            a.setType(AttendeeType.Required);
            return a;
        }).collect(Collectors.toList());
    }

    private EventSummary toSummary(Event e) {
        if (e == null) return null;
        String start = e.getStart() != null ? e.getStart().getDateTime() : null;
        String end = e.getEnd() != null ? e.getEnd().getDateTime() : null;
        String tz = e.getStart() != null ? e.getStart().getTimeZone() : null;
        String location = e.getLocation() != null ? e.getLocation().getDisplayName() : null;
        String organizer = e.getOrganizer() != null && e.getOrganizer().getEmailAddress() != null
                ? e.getOrganizer().getEmailAddress().getAddress() : null;
        List<String> attendees = e.getAttendees() != null
                ? e.getAttendees().stream()
                    .filter(a -> a.getEmailAddress() != null)
                    .map(a -> a.getEmailAddress().getAddress())
                    .collect(Collectors.toList())
                : List.of();
        return new EventSummary(e.getId(), e.getSubject(), start, end, tz, location, attendees, organizer,
                Boolean.TRUE.equals(e.getIsOnlineMeeting()));
    }
}
