package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

/**
 * What a user presents to log in.
 *
 * @param login email or CPF
 */
public record Credentials(String login, String password) {

    public Credentials {
        if (login == null || login.isBlank() || password == null || password.isBlank()) {
            throw new InvalidRequestException("Login and password are required!");
        }
    }

    @Override
    public String toString() {
        return "Credentials[***]";
    }
}
