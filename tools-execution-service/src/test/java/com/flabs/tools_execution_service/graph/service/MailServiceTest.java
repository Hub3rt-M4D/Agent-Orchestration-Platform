package com.flabs.tools_execution_service.graph.service;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.graph.model.ForwardMailRequest;
import com.flabs.tools_execution_service.graph.model.MessageSummary;
import com.flabs.tools_execution_service.graph.model.ReplyMailRequest;
import com.flabs.tools_execution_service.graph.model.SendMailRequest;
import com.microsoft.graph.models.EmailAddress;
import com.microsoft.graph.models.Message;
import com.microsoft.graph.models.MessageCollectionResponse;
import com.microsoft.graph.models.Recipient;
import com.microsoft.graph.serviceclient.GraphServiceClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    GraphServiceClient client;

    private final MailService service = new MailService();

    @Test
    void listMessages_returnsMappedMessageList() {
        Message msg = buildMessage("msg-1", "Hello world", "sender@example.com");
        MessageCollectionResponse response = mock(MessageCollectionResponse.class);
        when(response.getValue()).thenReturn(List.of(msg));
        when(client.me().messages().get(any())).thenReturn(response);

        List<MessageSummary> result = service.listMessages(client, 10, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("msg-1");
        assertThat(result.get(0).subject()).isEqualTo("Hello world");
        assertThat(result.get(0).from()).isEqualTo("sender@example.com");
    }

    @Test
    void listMessages_nullResponse_returnsEmptyList() {
        when(client.me().messages().get(any())).thenReturn(null);

        List<MessageSummary> result = service.listMessages(client, 10, null);

        assertThat(result).isEmpty();
    }

    @Test
    void getMessage_returnsMappedSummaryWithBody() {
        Message msg = buildMessage("msg-2", "Subject", "from@example.com");
        com.microsoft.graph.models.ItemBody body = mock(com.microsoft.graph.models.ItemBody.class);
        when(body.getContent()).thenReturn("<p>body content</p>");
        when(msg.getBody()).thenReturn(body);
        when(client.me().messages().byMessageId("msg-2").get(any())).thenReturn(msg);

        MessageSummary result = service.getMessage(client, "msg-2");

        assertThat(result.id()).isEqualTo("msg-2");
        assertThat(result.bodyContent()).isEqualTo("<p>body content</p>");
    }

    @Test
    void sendMail_callsGraphSendMailEndpoint() {
        SendMailRequest request = new SendMailRequest(
                List.of("to@example.com"), null, null,
                "Test Subject", "Test body", false, true);

        service.sendMail(client, request);

        verify(client.me().sendMail()).post(any());
    }

    @Test
    void replyToMail_callsReplyEndpoint() {
        service.replyToMail(client, "msg-1", new ReplyMailRequest("Thanks!"));

        verify(client.me().messages().byMessageId("msg-1").reply()).post(any());
    }

    @Test
    void forwardMail_callsForwardEndpoint() {
        service.forwardMail(client, "msg-1",
                new ForwardMailRequest(List.of("fwd@example.com"), "FYI"));

        verify(client.me().messages().byMessageId("msg-1").forward()).post(any());
    }

    @Test
    void deleteMail_callsDeleteEndpoint() {
        service.deleteMail(client, "msg-1");

        verify(client.me().messages().byMessageId("msg-1")).delete();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Message buildMessage(String id, String subject, String fromAddress) {
        Message msg = mock(Message.class);
        when(msg.getId()).thenReturn(id);
        when(msg.getSubject()).thenReturn(subject);
        Recipient from = mock(Recipient.class);
        EmailAddress ea = mock(EmailAddress.class);
        when(ea.getAddress()).thenReturn(fromAddress);
        when(from.getEmailAddress()).thenReturn(ea);
        when(msg.getFrom()).thenReturn(from);
        when(msg.getReceivedDateTime()).thenReturn(null);
        when(msg.getIsRead()).thenReturn(true);
        when(msg.getBodyPreview()).thenReturn("Preview...");
        when(msg.getBody()).thenReturn(null);
        return msg;
    }
}
