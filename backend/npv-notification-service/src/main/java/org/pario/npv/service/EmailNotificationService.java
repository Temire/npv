package org.pario.npv.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.exception.ApplicationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Delivers transactional email. Every platform template is HTML, so bodies that
 * contain markup are sent as {@code text/html} with a plain-text alternative;
 * anything else is sent as plain text.
 */
@Service
@Slf4j
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailNotificationService(JavaMailSender mailSender,
                                    @Value("${notification.mail.from:}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public void send(String to, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, isHtml(body), StandardCharsets.UTF_8.name());
            if (StringUtils.hasText(from)) {
                helper.setFrom(from);
            }
            helper.setTo(to);
            helper.setSubject(subject);
            if (isHtml(body)) {
                helper.setText(toPlainText(body), body);
            } else {
                helper.setText(body, false);
            }
            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Unable to build email for subject {}", subject, e);
            throw new ApplicationException("Unable to send the notification email", "91-81", 500);
        }
    }

    /** Retained for callers that still use the original method name. */
    public void sendEmail(String to, String subject, String messageBody) {
        send(to, subject, messageBody);
    }

    static boolean isHtml(String body) {
        if (!StringUtils.hasText(body)) {
            return false;
        }
        var lower = body.toLowerCase(Locale.ROOT);
        return lower.contains("<html") || lower.contains("<body") || lower.contains("<p>")
               || lower.contains("<br") || lower.contains("<div") || lower.contains("<a ");
    }

    /** Best-effort plain-text alternative so non-HTML clients stay readable. */
    static String toPlainText(String html) {
        return html.replaceAll("(?is)<(script|style)[^>]*>.*?</\\1>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|tr|h[1-6]|li)>", "\n")
                .replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }
}
