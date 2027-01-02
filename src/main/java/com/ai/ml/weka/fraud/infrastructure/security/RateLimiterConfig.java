package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.IRateLimiter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(RateLimiterProperties.class)
public class RateLimiterConfig {
    @Bean
    IRateLimiter requestRateLimiter(RateLimiterProperties properties, Clock clock) {
        return new InMemoryRateLimiter(properties.maxTrackedClients(), clock);
    }
}
