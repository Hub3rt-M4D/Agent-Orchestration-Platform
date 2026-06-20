package com.flabs.tools_execution_service.graph.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.graph.model.ForwardMailRequest;
import com.flabs.tools_execution_service.graph.model.MessageSummary;
import com.flabs.tools_execution_service.graph.model.ReplyMailRequest;
import com.flabs.tools_execution_service.graph.model.SendMailRequest;
import com.microsoft.graph.users.item.messages.item.forward.ForwardPostRequestBody;
import com.microsoft.graph.users.item.messages.item.reply.ReplyPostRequestBody;
import com.microsoft.graph.users.item.sendmail.SendMailPostRequestBody;
import com.microsoft.graph.models.BodyType;
import com.microsoft.graph.models.EmailAddress;
import com.microsoft.graph.models.ItemBody;
import com.microsoft.graph.models.Message;
import com.microsoft.graph.models.Recipient;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@Service
public class MailService {

    public List<MessageSummary> listMessages(GraphServiceClient client, int top, String filter) {
        var response = client.me().messages().get(config -> {
            config.queryParameters.select = new String[]{"id", "subject", "from", "receivedDateTime", "isRead", "bodyPreview"};
            config.queryParameters.top = top;
            config.queryParameters.orderby = new String[]{"receivedDateTime desc"};
            if (filter != null && !filter.isBlank()) {
                config.queryParameters.filter = filter;
            }
        });
        if (response == null || response.getValue() == null) return List.of();
        return response.getValue().stream().map(m -> toSummary(m, false)).collect(Collectors.toList());
    }

    public MessageSummary getMessage(GraphServiceClient client, String messageId) {
        var message = client.me().messages().byMessageId(messageId).get(config ->
            config.queryParameters.select = new String[]{"id", "subject", "from", "receivedDateTime", "isRead", "bodyPreview", "body"}
        );
        return toSummary(message, true);
    }

    public void sendMail(GraphServiceClient client, SendMailRequest request) {
        var body = new SendMailPostRequestBody();
        var message = new Message();
        message.setSubject(request.subject());

        var itemBody = new ItemBody();
        itemBody.setContent(request.body());
        itemBody.setContentType(request.htmlBody() ? BodyType.Html : BodyType.Text);
        message.setBody(itemBody);

        message.setToRecipients(toRecipients(request.to()));
        if (request.cc() != null) message.setCcRecipients(toRecipients(request.cc()));
        if (request.bcc() != null) message.setBccRecipients(toRecipients(request.bcc()));

        body.setMessage(message);
        body.setSaveToSentItems(request.saveToSentItems());
        client.me().sendMail().post(body);
    }

    public void replyToMail(GraphServiceClient client, String messageId, ReplyMailRequest request) {
        var body = new ReplyPostRequestBody();
        body.setComment(request.comment());
        client.me().messages().byMessageId(messageId).reply().post(body);
    }

    public void forwardMail(GraphServiceClient client, String messageId, ForwardMailRequest request) {
        var body = new ForwardPostRequestBody();
        body.setComment(request.comment());
        body.setToRecipients(toRecipients(request.to()));
        client.me().messages().byMessageId(messageId).forward().post(body);
    }

    public void deleteMail(GraphServiceClient client, String messageId) {
        client.me().messages().byMessageId(messageId).delete();
    }

    private List<Recipient> toRecipients(List<String> emails) {
        if (emails == null) return List.of();
        return emails.stream().map(email -> {
            var r = new Recipient();
            var ea = new EmailAddress();
            ea.setAddress(email);
            r.setEmailAddress(ea);
            return r;
        }).collect(Collectors.toList());
    }

    private MessageSummary toSummary(Message m, boolean includeBody) {
        if (m == null) return null;
        String from = m.getFrom() != null && m.getFrom().getEmailAddress() != null
                ? m.getFrom().getEmailAddress().getAddress() : null;
        String received = m.getReceivedDateTime() != null ? m.getReceivedDateTime().toString() : null;
        String bodyContent = (includeBody && m.getBody() != null) ? m.getBody().getContent() : null;
        return new MessageSummary(m.getId(), m.getSubject(), from, received,
                Boolean.TRUE.equals(m.getIsRead()), m.getBodyPreview(), bodyContent);
    }
}
