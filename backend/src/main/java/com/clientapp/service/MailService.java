package com.clientapp.service;

import com.clientapp.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends invitation emails over SMTP (settings from MAIL_* env vars).
 * In development, when MAIL_HOST is empty, the message is logged instead.
 * In production (app.mail.required=true) the app refuses to start without SMTP settings.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties props;
    private final String mailHost;

    public MailService(ObjectProvider<JavaMailSender> mailSender, AppProperties props,
                       @Value("${spring.mail.host:}") String mailHost) {
        this.mailSender = mailSender;
        this.props = props;
        this.mailHost = mailHost;
    }

    @PostConstruct
    void checkConfiguration() {
        if (props.mail().required() && !isConfigured()) {
            throw new IllegalStateException("MAIL_HOST must be set when app.mail.required=true (production)");
        }
    }

    public boolean isConfigured() {
        return mailHost != null && !mailHost.isBlank() && mailSender.getIfAvailable() != null;
    }

    /** @return true if the email was sent, false if it was only logged (dev mode). */
    public boolean send(String to, String subject, String body) {
        if (!isConfigured()) {
            log.info("Email not configured; would send to {}: {}\n{}", to, subject, body);
            return false;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.mail().from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.getObject().send(message);
        return true;
    }
}
