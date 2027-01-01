package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PasswordTest {
    private static final String INVALID = "Invalid password!";
    private static final String TOO_SHORT = "Password must have at least 8 characters!";

    @ParameterizedTest
    @ValueSource(ints = {8, 72})
    void acceptsTheLengthLimits(int length) {
        String value = "a".repeat(length);

        assertThat(new Password(value).value()).isEqualTo(value);
    }

    @Test
    void keepsTheValueExactlyAsTyped() {
        assertThat(new Password("  Secret 1  ").value()).isEqualTo("  Secret 1  ");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"        "})
    void rejectsAMissingOrBlankPassword(String value) {
        assertRejected(value, INVALID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "short-p"})
    void tellsTheMinimumLengthOfAShortPassword(String value) {
        assertRejected(value, TOO_SHORT);
    }

    @Test
    void limitsTheSizeInBytesRatherThanCharacters() {
        String twoBytes = "é";

        assertThat(new Password(twoBytes.repeat(36)).value()).hasSize(36);
        assertRejected(twoBytes.repeat(37), INVALID);
        assertRejected("a".repeat(73), INVALID);
    }

    @Test
    void neverExposesTheValueAsText() {
        assertThat(new Password("correct-horse-battery")).hasToString("Password[***]");
    }

    private static void assertRejected(String value, String message) {
        assertThatThrownBy(() -> new Password(value))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(message);
    }
}
