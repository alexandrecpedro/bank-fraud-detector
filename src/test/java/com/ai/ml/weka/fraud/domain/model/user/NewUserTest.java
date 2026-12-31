package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class NewUserTest {
    private static final Email EMAIL = new Email("ana@example.com");
    private static final Cpf CPF = new Cpf("52998224725");
    private static final Password PASSWORD = new Password("a-long-password");

    @Test
    void requiresTheEmailCpfPasswordAndRole() {
        assertRejected(null, CPF, PASSWORD, ERole.CLIENT);
        assertRejected(EMAIL, null, PASSWORD, ERole.CLIENT);
        assertRejected(EMAIL, CPF, null, ERole.CLIENT);
        assertRejected(EMAIL, CPF, PASSWORD, null);
    }

    private static void assertRejected(Email email, Cpf cpf, Password password, ERole role) {
        assertThatThrownBy(() -> new NewUser("Ana", email, cpf, password, role))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Email, CPF, password and role are required!");
    }
}
