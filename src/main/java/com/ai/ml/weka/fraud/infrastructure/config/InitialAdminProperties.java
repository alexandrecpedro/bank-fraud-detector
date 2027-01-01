package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.domain.model.user.*;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;
import java.util.stream.Stream;

/**
 * Data of the administrator registered at startup. There are no default values.
 *
 * @param name     name of the administrator
 * @param username login name
 * @param password first password
 * @param email    contact used to recover the password
 */
@ConfigurationProperties(InitialAdminProperties.PREFIX)
public record InitialAdminProperties(String name, String username, String password, String email) {

    public static final String PREFIX = "fraud.security.initial-admin";

    /**
     * Whether no value was informed, so there is no administrator to register.
     */
    public boolean isNotConfigured() {
        return Stream.of(name, username, password, email)
            .map(value -> Objects.toString(value, ""))
            .allMatch(String::isBlank);
    }

    /**
     * Validates the values with the same rules of any other user.
     */
    public NewUser toNewUser() {
        return new NewUser(
            new PersonName(name),
            new Username(username),
            new Email(email),
            null,
            new Password(password),
            ERole.ADMIN);
    }

    @Override
    public String toString() {
        return "InitialAdminProperties[***]";
    }
}
