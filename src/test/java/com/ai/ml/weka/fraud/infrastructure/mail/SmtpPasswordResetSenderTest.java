package com.ai.ml.weka.fraud.infrastructure.mail;

import com.ai.ml.weka.fraud.domain.model.user.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class SmtpPasswordResetSenderTest {

    private static final PasswordResetMailProperties PROPERTIES =
        new PasswordResetMailProperties("no-reply@example.com", "Your password reset code");
    private static final Email EMAIL = new Email("ana@example.com");

    private final String code = UUID.randomUUID().toString();

    @Mock
    private JavaMailSender mailSender;

    @Captor
    private ArgumentCaptor<SimpleMailMessage> mailMessage;

    private SmtpPasswordResetSender smtpPasswordResetSender;

    @BeforeEach
    void setUp() {
        this.smtpPasswordResetSender = new SmtpPasswordResetSender(this.mailSender, PROPERTIES);
    }

    @Test
    void sendsTheCodeToTheUser() {
        this.smtpPasswordResetSender.send(EMAIL, this.code);

        verify(this.mailSender).send(this.mailMessage.capture());
        SimpleMailMessage sent = this.mailMessage.getValue();
        assertThat(sent.getFrom()).isEqualTo(PROPERTIES.from());
        assertThat(sent.getTo()).containsExactly(EMAIL.value());
        assertThat(sent.getSubject()).isEqualTo(PROPERTIES.subject());
        assertThat(sent.getText()).contains(this.code);
    }

    @Test
    void logsAFailureWithoutTheCodeOrTheAddress(CapturedOutput output) {
        doThrow(new MailSendException("Rejected " + EMAIL.value() + " " + this.code))
            .when(this.mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> this.smtpPasswordResetSender.send(EMAIL, this.code)).doesNotThrowAnyException();

        assertThat(output)
            .contains(EMAIL.masked(), MailSendException.class.getSimpleName())
            .doesNotContain(EMAIL.value(), this.code);
    }
}
