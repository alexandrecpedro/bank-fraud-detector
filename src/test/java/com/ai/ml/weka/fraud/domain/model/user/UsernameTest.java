package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class UsernameTest {
    @Test
    void trimsAndLowerCasesTheUsername() {
        assertThat(new Username("  Jane.Doe  ").value()).isEqualTo("jane.doe");
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "jane_doe-2", "abcdefghijklmnopqrstuvwxyz1234"})
    void acceptsAValidUsername(String input) {
        assertThat(new Username(input).value()).isEqualTo(input);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "ab",
        "abcdefghijklmnopqrstuvwxyz12345",
        "1jane",
        "12345678909",
        ".jane",
        "jane doe",
        "jane@example.com",
        "joão"
    })
    void rejectsAnInvalidUsername(String input) {
        assertThatThrownBy(() -> new Username(input))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_USERNAME.message());
    }
}
