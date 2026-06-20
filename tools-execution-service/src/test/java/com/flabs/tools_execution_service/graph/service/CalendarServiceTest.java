package com.flabs.tools_execution_service.graph.service;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.graph.model.CreateEventRequest;
import com.flabs.tools_execution_service.graph.model.EventSummary;
import com.flabs.tools_execution_service.graph.model.UpdateEventRequest;
import com.microsoft.graph.models.DateTimeTimeZone;
import com.microsoft.graph.models.Event;
import com.microsoft.graph.models.EventCollectionResponse;
import com.microsoft.graph.serviceclient.GraphServiceClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalendarServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    GraphServiceClient client;

    private final CalendarService service = new CalendarService();

    @Test
    void listEvents_returnsMappedEventList() {
        Event event = buildEvent("evt-1", "Team Sync", "2024-01-15T10:00:00", "2024-01-15T11:00:00");
        EventCollectionResponse response = mock(EventCollectionResponse.class);
        when(response.getValue()).thenReturn(List.of(event));
        when(client.me().events().get(any())).thenReturn(response);

        List<EventSummary> result = service.listEvents(client, 10, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("evt-1");
        assertThat(result.get(0).subject()).isEqualTo("Team Sync");
        assertThat(result.get(0).start()).isEqualTo("2024-01-15T10:00:00");
    }

    @Test
    void listEvents_nullResponse_returnsEmptyList() {
        when(client.me().events().get(any())).thenReturn(null);

        List<EventSummary> result = service.listEvents(client, 10, null);

        assertThat(result).isEmpty();
    }

    @Test
    void getEvent_returnsMappedSummary() {
        Event event = buildEvent("evt-2", "1:1 Meeting", "2024-01-16T14:00:00", "2024-01-16T14:30:00");
        when(client.me().events().byEventId("evt-2").get()).thenReturn(event);

        EventSummary result = service.getEvent(client, "evt-2");

        assertThat(result.id()).isEqualTo("evt-2");
        assertThat(result.subject()).isEqualTo("1:1 Meeting");
        assertThat(result.end()).isEqualTo("2024-01-16T14:30:00");
    }

    @Test
    void createEvent_callsPostAndReturnsSummary() {
        Event created = buildEvent("evt-3", "Sprint Planning", "2024-01-20T09:00:00", "2024-01-20T10:00:00");
        when(client.me().events().post(any())).thenReturn(created);

        CreateEventRequest request = new CreateEventRequest(
                "Sprint Planning", "Agenda...", false,
                "2024-01-20T09:00:00", "2024-01-20T10:00:00",
                "UTC", List.of("dev@example.com"), null);

        EventSummary result = service.createEvent(client, request);

        assertThat(result.id()).isEqualTo("evt-3");
        assertThat(result.subject()).isEqualTo("Sprint Planning");
    }

    @Test
    void updateEvent_callsPatchAndReturnsSummary() {
        Event updated = buildEvent("evt-4", "Updated Meeting", "2024-01-21T15:00:00", "2024-01-21T16:00:00");
        when(client.me().events().byEventId("evt-4").patch(any())).thenReturn(updated);

        UpdateEventRequest request = new UpdateEventRequest(
                "Updated Meeting", null, false, null, null, null, null, null);

        EventSummary result = service.updateEvent(client, "evt-4", request);

        assertThat(result.subject()).isEqualTo("Updated Meeting");
        verify(client.me().events().byEventId("evt-4")).patch(any());
    }

    @Test
    void deleteEvent_callsDeleteEndpoint() {
        service.deleteEvent(client, "evt-5");

        verify(client.me().events().byEventId("evt-5")).delete();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Event buildEvent(String id, String subject, String startTime, String endTime) {
        Event event = mock(Event.class);
        when(event.getId()).thenReturn(id);
        when(event.getSubject()).thenReturn(subject);

        DateTimeTimeZone start = mock(DateTimeTimeZone.class);
        when(start.getDateTime()).thenReturn(startTime);
        when(start.getTimeZone()).thenReturn("UTC");
        when(event.getStart()).thenReturn(start);

        DateTimeTimeZone end = mock(DateTimeTimeZone.class);
        when(end.getDateTime()).thenReturn(endTime);
        when(event.getEnd()).thenReturn(end);

        when(event.getLocation()).thenReturn(null);
        when(event.getAttendees()).thenReturn(List.of());
        when(event.getOrganizer()).thenReturn(null);
        when(event.getIsOnlineMeeting()).thenReturn(false);
        return event;
    }
}
