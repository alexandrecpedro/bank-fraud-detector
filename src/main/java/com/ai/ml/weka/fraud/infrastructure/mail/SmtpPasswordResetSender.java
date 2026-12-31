package com.ai.ml.weka.fraud.infrastructure.mail;

import com.ai.ml.weka.fraud.application.port.out.IPasswordResetSender;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Sends the password reset code by SMTP, outside the request thread.
 */
@Component
public class SmtpPasswordResetSender implements IPasswordResetSender {

    private static final Logger LOGGER = LoggerFactory.getLogger(SmtpPasswordResetSender.class);
    private static final String BODY = """
        Use this code to set a new password:

        %s

        If you did not ask for it, ignore this email.
        """;

    private final JavaMailSender mailSender;
    private final PasswordResetMailProperties properties;

    public SmtpPasswordResetSender(JavaMailSender mailSender, PasswordResetMailProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Async
    @Override
    public void send(Email email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(this.properties.from());
        message.setTo(email.value());
        message.setSubject(this.properties.subject());
        message.setText(BODY.formatted(code));

        try {
            this.mailSender.send(message);
        } catch (MailException failure) {
            // Only the type: the exception message may carry the address or the content.
            LOGGER.error("Could not send the password reset code to {}: {}",
                email, failure.getClass().getSimpleName());
        }
    }
}
