package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.support.TestApiKeys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class Sha256ApiKeyAuthenticatorTest {
    private final IApiKeyAuthenticator apiKeyAuthenticator = new Sha256ApiKeyAuthenticator(
        new ApiKeyConfig.ApiKeyProperties(Map.of(
            ERole.CLIENT, TestApiKeys.hashOf(TestApiKeys.CLIENT),
            ERole.ADMIN, TestApiKeys.hashOf(TestApiKeys.ADMIN))));

    @Test
    void recognisesTheClientKey() {
        assertThat(this.apiKeyAuthenticator.authenticate(TestApiKeys.CLIENT)).contains(ERole.CLIENT);
    }

    @Test
    void recognisesTheAdminKey() {
        assertThat(this.apiKeyAuthenticator.authenticate(TestApiKeys.ADMIN)).contains(ERole.ADMIN);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "",
        "   ",
        "unknown-key",
        "TEST-ADMIN-API-KEY",
        " " + TestApiKeys.ADMIN
    })
    void rejectsAnyOtherValue(String rawKey) {
        assertThat(this.apiKeyAuthenticator.authenticate(rawKey)).isEmpty();
    }

    @Test
    void rejectsTheStoredHashAsAKey() {
        assertThat(this.apiKeyAuthenticator.authenticate(TestApiKeys.hashOf(TestApiKeys.ADMIN))).isEmpty();
    }
}
