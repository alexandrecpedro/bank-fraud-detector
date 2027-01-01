package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class NewUserTest {
    private static final PersonName NAME = new PersonName("Ana");
    private static final Username USERNAME = new Username("ana");
    private static final Email EMAIL = new Email("ana@example.com");
    private static final Mobile MOBILE = new Mobile("11987654321");
    private static final Password PASSWORD = new Password("a-long-password");

    @Test
    void acceptsASingleContact() {
        assertThatCode(() -> new NewUser(NAME, USERNAME, EMAIL, null, PASSWORD, ERole.CLIENT))
            .doesNotThrowAnyException();
        assertThatCode(() -> new NewUser(NAME, USERNAME, null, MOBILE, PASSWORD, ERole.CLIENT))
            .doesNotThrowAnyException();
    }

    @Test
    void requiresTheNameUsernameContactPasswordAndRole() {
        assertRejected(null, USERNAME, EMAIL, PASSWORD, ERole.CLIENT);
        assertRejected(NAME, null, EMAIL, PASSWORD, ERole.CLIENT);
        assertRejected(NAME, USERNAME, null, PASSWORD, ERole.CLIENT);
        assertRejected(NAME, USERNAME, EMAIL, null, ERole.CLIENT);
        assertRejected(NAME, USERNAME, EMAIL, PASSWORD, null);
    }

    private static void assertRejected(PersonName name, Username username, Email email, Password password, ERole role) {
        assertThatThrownBy(() -> new NewUser(name, username, email, null, password, role))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_REQUEST.message());
    }
}
