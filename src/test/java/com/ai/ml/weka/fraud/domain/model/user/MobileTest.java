package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class MobileTest {
    @ParameterizedTest
    @ValueSource(strings = {
        "11987654321",
        "(11) 98765-4321",
        "11.98765.4321",
        "+55 11 98765-4321",
        "  +55 (11) 98765-4321  ",
        "\u2003+55 11 98765-4321\u2003" // unicode spaces, removed only by strip()
    })
    void keepsOnlyTheAreaCodeAndNumber(String input) {
        assertThat(new Mobile(input).value()).isEqualTo("11987654321");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "   ",              // blank
        "1198765432",       // too short
        "119876543210",     // too long
        "1133334444",       // landline
        "11887654321",      // number does not start with 9
        "01987654321",      // invalid area code
        "5511987654321",    // country code without the plus sign
        "+1 11 98765-4321", // another country
        "1198765432a"       // not a digit
    })
    void rejectsAnInvalidNumber(String input) {
        assertThatThrownBy(() -> new Mobile(input))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_MOBILE.message());
    }

    @Test
    void neverExposesTheFullNumberAsText() {
        Mobile mobile = new Mobile("11987654321");

        assertThat(mobile.masked()).isEqualTo("(**) *****-4321");
        assertThat(mobile).hasToString("(**) *****-4321");
    }
}
