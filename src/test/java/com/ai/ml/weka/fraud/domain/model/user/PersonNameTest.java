package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PersonNameTest {
    @Test
    void trimsTheNameAndKeepsItsCase() {
        assertThat(new PersonName("  João da Silva  ").value()).isEqualTo("João da Silva");
    }

    @Test
    void acceptsANameAtTheMaximumLength() {
        String name = "a".repeat(120);

        assertThat(new PersonName(name).value()).isEqualTo(name);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejectsAMissingName(String input) {
        assertThatThrownBy(() -> new PersonName(input))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_NAME.message());
    }

    @Test
    void rejectsANameAboveTheMaximumLength() {
        String name = "a".repeat(121);

        assertThatThrownBy(() -> new PersonName(name))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_NAME.message());
    }
}
