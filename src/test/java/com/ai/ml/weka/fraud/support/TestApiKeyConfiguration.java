package com.ai.ml.weka.fraud.support;

import com.ai.ml.weka.fraud.presentation.rest.security.authentication.ERole;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.util.Locale;
import java.util.Map;

/** Registers the hashes of the dummy keys, overriding any value from .env. */
@TestConfiguration(proxyBeanMethods = false)
public class TestApiKeyConfiguration {
    private static final String PROPERTY_PREFIX = "fraud.security.api-key-hashes.";
    private static final Map<ERole, String> KEYS = Map.of(
        ERole.CLIENT, TestApiKeys.CLIENT,
        ERole.ADMIN, TestApiKeys.ADMIN);

    @Bean
    DynamicPropertyRegistrar apiKeyHashes() {
        return registry -> KEYS.forEach((role, key) -> registry.add(
            PROPERTY_PREFIX + role.name().toLowerCase(Locale.ROOT),
            () -> TestApiKeys.hashOf(key)));
    }
}
