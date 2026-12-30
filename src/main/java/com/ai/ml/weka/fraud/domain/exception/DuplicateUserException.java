package com.ai.ml.weka.fraud.domain.exception;

public class DuplicateUserException extends RuntimeException {
    public DuplicateUserException() {
        super("A user with this email or CPF already exists!");
    }
}
