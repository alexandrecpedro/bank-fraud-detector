package com.ai.ml.weka.fraud.infrastructure.mail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PasswordResetMailPropertiesTest {
    private static final String FROM = "no-reply@example.com";
    private static final String SUBJECT = "Your password reset code";

    @Test
    void keepsTheSettings() {
        PasswordResetMailProperties properties = new PasswordResetMailProperties(FROM, SUBJECT);

        assertThat(properties.from()).isEqualTo(FROM);
        assertThat(properties.subject()).isEqualTo(SUBJECT);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void requiresTheSender(String from) {
        assertThatThrownBy(() -> new PasswordResetMailProperties(from, SUBJECT))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining(PasswordResetMailProperties.PREFIX + ".from");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void requiresTheSubject(String subject) {
        assertThatThrownBy(() -> new PasswordResetMailProperties(FROM, subject))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining(PasswordResetMailProperties.PREFIX + ".subject");
    }
}
