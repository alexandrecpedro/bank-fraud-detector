package com.ai.ml.weka.fraud.domain.exception;

public class DuplicateUserException extends RuntimeException {
    public DuplicateUserException() {
        super(EErrorMessage.USER_NOT_REGISTERED.message());
    }
}
