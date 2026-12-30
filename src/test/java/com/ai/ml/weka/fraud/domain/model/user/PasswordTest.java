package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PasswordTest {
    private static final String REJECTION = "Password must have at least 12 characters and at most 72 bytes!";

    @ParameterizedTest
    @ValueSource(ints = {12, 72})
    void acceptsTheLengthLimits(int length) {
        String value = "a".repeat(length);

        assertThat(new Password(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"            ", "short-passw"})
    void rejectsAMissingBlankOrShortPassword(String value) {
        assertThatThrownBy(() -> new Password(value))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(REJECTION);
    }

    @Test
    void limitsTheSizeInBytesRatherThanCharacters() {
        String twoBytes = "é";

        assertThat(new Password(twoBytes.repeat(36)).value()).hasSize(36);
        assertThatThrownBy(() -> new Password(twoBytes.repeat(37)))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(REJECTION);
    }

    @Test
    void neverExposesTheValueAsText() {
        assertThat(new Password("correct-horse-battery")).hasToString("Password[***]");
    }
}
