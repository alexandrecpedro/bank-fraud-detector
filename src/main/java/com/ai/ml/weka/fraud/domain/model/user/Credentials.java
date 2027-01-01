package com.ai.ml.weka.fraud.domain.model.user;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;

/**
 * What a user presents to log in.
 *
 * @param login    username
 * @param password raw password, never stored
 */
public record Credentials(String login, String password) {

    public Credentials {
        if (login == null || login.isBlank() || password == null || password.isBlank()) {
            throw new InvalidRequestException(EErrorMessage.INVALID_CREDENTIALS.message());
        }
    }

    @Override
    public String toString() {
        return "Credentials[***]";
    }
}
