package com.ai.ml.weka.fraud.domain.exception;

/**
 * Authentication failed. The message is deliberately the same for an unknown
 * user, a wrong password, an inactive account and a locked one, so that it
 * does not reveal which accounts exist.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super(EErrorMessage.INVALID_CREDENTIALS.message());
    }
}
