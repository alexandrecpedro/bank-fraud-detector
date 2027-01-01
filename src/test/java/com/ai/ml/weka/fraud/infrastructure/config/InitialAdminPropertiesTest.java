package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class InitialAdminPropertiesTest {
    private static final String NAME = "Initial Admin";
    private static final String USERNAME = "admin";
    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = UUID.randomUUID().toString();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void isNotConfiguredWhenEveryValueIsMissing(String value) {
        assertThat(new InitialAdminProperties(value, value, value, value).isNotConfigured()).isTrue();
    }

    @Test
    void isConfiguredWhenAnyValueIsInformed() {
        assertThat(new InitialAdminProperties("", USERNAME, "", "").isNotConfigured()).isFalse();
    }

    @Test
    void createsAnAdministratorWithoutMobile() {
        NewUser admin = new InitialAdminProperties(NAME, USERNAME, PASSWORD, EMAIL).toNewUser();

        assertThat(admin)
            .extracting(NewUser::name, NewUser::username, NewUser::email, NewUser::mobile, NewUser::role)
            .containsExactly(new PersonName(NAME), new Username(USERNAME), new Email(EMAIL), null, ERole.ADMIN);
        assertThat(admin.password().value()).isEqualTo(PASSWORD);
    }

    @ParameterizedTest
    @CsvSource({
        "'', admin, true, admin@example.com, INVALID_NAME",
        "Initial Admin, '', true, admin@example.com, INVALID_USERNAME",
        "Initial Admin, admin, false, admin@example.com, INVALID_PASSWORD",
        "Initial Admin, admin, true, '', INVALID_EMAIL"
    })
    void rejectsAPartialConfiguration(String name, String username, boolean hasPassword, String email, EErrorMessage expected) {
        InitialAdminProperties properties =
            new InitialAdminProperties(name, username, hasPassword ? PASSWORD : "", email);

        assertThatThrownBy(properties::toNewUser)
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(expected.message());
    }

    @Test
    void neverShowsItsValues() {
        InitialAdminProperties properties = new InitialAdminProperties(NAME, USERNAME, PASSWORD, EMAIL);

        assertThat(properties.toString()).doesNotContain(NAME, USERNAME, PASSWORD, EMAIL);
    }
}
