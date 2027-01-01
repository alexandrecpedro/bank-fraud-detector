package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CredentialsTest {
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void requiresTheLoginAndThePassword(String missing) {
        assertRejected(missing, "a-long-password");
        assertRejected("ana@example.com", missing);
    }

    @Test
    void neverExposesTheLoginOrPasswordAsText() {
        assertThat(new Credentials("ana@example.com", "a-long-password"))
            .hasToString("Credentials[***]");
    }

    private static void assertRejected(String login, String password) {
        assertThatThrownBy(() -> new Credentials(login, password))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_CREDENTIALS.message());
    }
}
