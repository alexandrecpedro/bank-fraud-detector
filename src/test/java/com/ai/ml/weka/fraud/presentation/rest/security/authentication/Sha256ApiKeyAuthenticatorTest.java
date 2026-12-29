package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class Sha256ApiKeyAuthenticatorTest {
    // SHA-256 of "test-client-api-key" and "test-admin-api-key"
    private static final String CLIENT_HASH = "370899dca2cbc73ba7f3cf599efd6a1c9662894fe9b279433ffcb5357e4f3b8b";
    private static final String ADMIN_HASH = "18ad369535e9de5de7ccc0595f786d1e8ccbd03252d355f6fdf2378c6808b8d1";

    private final IApiKeyAuthenticator apiKeyAuthenticator = new Sha256ApiKeyAuthenticator(
        new ApiKeyConfig.ApiKeyProperties(Map.of(ERole.CLIENT, CLIENT_HASH, ERole.ADMIN, ADMIN_HASH)));

    @Test
    void recognisesTheClientKey() {
        assertThat(this.apiKeyAuthenticator.authenticate("test-client-api-key")).contains(ERole.CLIENT);
    }

    @Test
    void recognisesTheAdminKey() {
        assertThat(this.apiKeyAuthenticator.authenticate("test-admin-api-key")).contains(ERole.ADMIN);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "",
        "   ",
        "unknown-key",
        "TEST-ADMIN-API-KEY",
        " test-admin-api-key",
        ADMIN_HASH
    })
    void rejectsAnyOtherValue(String rawKey) {
        assertThat(this.apiKeyAuthenticator.authenticate(rawKey)).isEmpty();
    }
}
