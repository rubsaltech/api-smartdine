package com.rubsaltech.smartdine.platform.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import com.rubsaltech.smartdine.common.exception.BadRequestException;
import org.springframework.mail.MailException;
import jakarta.mail.MessagingException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Sends plain-text emails: through Microsoft 365 (Graph) when app.mail.microsoft.* is filled in,
 * else through the SMTP server in spring.mail.* when MAIL_HOST is set. With neither, nothing is
 * sent and the message is written to the server log, so sign-up and password reset still work for testing.
 */
@Component
public class EmailSender {

    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final String host;
    private final MicrosoftGraphMailer microsoft;

    public EmailSender(ObjectProvider<JavaMailSender> mailSender,
                       @Value("${app.mail.from:}") String from,
                       @Value("${spring.mail.host:}") String host,
                       MicrosoftGraphMailer microsoft) {
        this.mailSender = mailSender;
        this.from = from;
        this.host = host;
        this.microsoft = microsoft;
    }

    public void send(String to, EmailTemplates.Email email) {
        String subject = email.subject();
        String body = email.text();
        if (microsoft.isConfigured()) {
            try {
                microsoft.send(from, to, subject, email.html());
                return;
            } catch (RuntimeException e) {
                // Wrong tenant/client id or secret, missing Mail.Send permission, or unknown sender mailbox.
                log.error("Could not send email to {} via Microsoft 365 ({}). Subject: {}\n{}", to, e.getMessage(), subject, body);
                throw new BadRequestException("We could not send the email right now. Please try again later.");
            }
        }
        JavaMailSender sender = host.isBlank() ? null : mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("No mail server configured - email to {} not sent. Subject: {}\n{}", to, subject, body);
            return;
        }
        try {
            var message = sender.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, "UTF-8");
            if (!from.isBlank()) {
                helper.setFrom(from, "SmartDine");
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, email.html()); // plain text + HTML alternative
            sender.send(message);
        } catch (MailException | MessagingException | java.io.UnsupportedEncodingException e) {
            // Wrong mailbox / password in spring.mail.*, or the mail server is unreachable.
            log.error("Could not send email to {} ({}). Subject: {}\n{}", to, e.getMessage(), subject, body);
            throw new BadRequestException("We could not send the email right now. Please try again later.");
        }
    }
}
