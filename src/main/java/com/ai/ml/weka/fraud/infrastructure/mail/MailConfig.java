package com.ai.ml.weka.fraud.infrastructure.mail;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Registers the mail settings and lets emails be sent outside the request thread.
 */
@Configuration
@EnableAsync
@EnableConfigurationProperties(PasswordResetMailProperties.class)
public class MailConfig {
}
