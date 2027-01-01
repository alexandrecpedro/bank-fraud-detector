package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class EmailTest {
    @Test
    void trimsAndLowerCasesTheAddress() {
        assertThat(new Email("  Jane.Doe@Example.COM  ").value()).isEqualTo("jane.doe@example.com");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "jane.example.com",
        "@example.com",
        "jane@",
        "jane@example",
        "jane@@example.com",
        "jane doe@example.com"
    })
    void rejectsAnInvalidAddress(String input) {
        assertThatThrownBy(() -> new Email(input))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_EMAIL.message());
    }

    @Test
    void rejectsAnAddressLongerThan254Characters() {
        String tooLong = "a".repeat(243) + "@example.com";

        assertThatThrownBy(() -> new Email(tooLong))
            .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void neverExposesTheFullAddressAsText() {
        Email email = new Email("jane.doe@example.com");

        assertThat(email.masked()).isEqualTo("j***@example.com");
        assertThat(email).hasToString("j***@example.com");
    }
}
