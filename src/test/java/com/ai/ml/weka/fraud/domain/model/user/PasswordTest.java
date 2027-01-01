package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PasswordTest {
    private static final int MIN_LENGTH = 8;
    private static final String INVALID = EErrorMessage.INVALID_PASSWORD.message();
    private static final String TOO_SHORT = EErrorMessage.SHORT_PASSWORD.message(MIN_LENGTH);

    @ParameterizedTest
    @ValueSource(ints = {MIN_LENGTH, 72})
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
