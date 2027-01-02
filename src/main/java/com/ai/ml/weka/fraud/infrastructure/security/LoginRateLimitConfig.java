package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.ILoginRateLimiter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Provides the limiter of login attempts, configured by {@link LoginRateLimitProperties}.
 */
@Configuration
@EnableConfigurationProperties(LoginRateLimitProperties.class)
public class LoginRateLimitConfig {

    @Bean
    ILoginRateLimiter loginRateLimiter(LoginRateLimitProperties properties, Clock clock) {
        return new InMemoryLoginRateLimiter(
            new InMemoryRateLimiter(properties.maxTrackedLogins(), clock), properties.limit());
    }
}
