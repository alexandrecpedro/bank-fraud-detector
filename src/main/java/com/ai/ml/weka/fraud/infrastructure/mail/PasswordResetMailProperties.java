package com.ai.ml.weka.fraud.infrastructure.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the email that carries the password reset code.
 *
 * @param from    address the email is sent from
 * @param subject subject line of the email
 */
@ConfigurationProperties(PasswordResetMailProperties.PREFIX)
public record PasswordResetMailProperties(String from, String subject) {

    public static final String PREFIX = "fraud.mail.password-reset";

    public PasswordResetMailProperties {
        requireText(from, "from");
        requireText(subject, "subject");
    }

    private static void requireText(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(PREFIX + "." + property + " is required!");
        }
    }
}
