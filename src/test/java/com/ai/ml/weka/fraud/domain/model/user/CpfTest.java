package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CpfTest {
    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "529.982.247-25", "  529.982.247-25  "})
    void keepsOnlyTheElevenDigits(String input) {
        assertThat(new Cpf(input).value()).isEqualTo("52998224725");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "5299822472",     // too short
        "529982247250",   // too long
        "5299822472a",    // not a digit
        "11111111111",    // single repeated digit
        "52998224715",    // wrong first check digit
        "52998224724"     // wrong second check digit
    })
    void rejectsAnInvalidNumber(String input) {
        assertThatThrownBy(() -> new Cpf(input))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_CPF.message());
    }

    @Test
    void neverExposesTheFullNumberAsText() {
        Cpf cpf = new Cpf("52998224725");

        assertThat(cpf.masked()).isEqualTo("***.982.247-**");
        assertThat(cpf).hasToString("***.982.247-**");
    }
}
