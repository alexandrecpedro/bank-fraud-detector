package com.ai.ml.weka.fraud.domain.exception;

/**
 * Standard error messages. They tell the caller as little as possible about the rules behind them.
 */
public enum EErrorMessage {
    INVALID_CPF("Invalid CPF!"),
    INVALID_CREDENTIALS("Invalid credentials!"),
    INVALID_EMAIL("Invalid email!"),
    INVALID_NAME("Invalid name!"),
    INVALID_PASSWORD("Invalid password!"),
    INVALID_USERNAME("Invalid username!"),
    OPERATION_NOT_ALLOWED("Operation not allowed!"),
    SHORT_PASSWORD("Password must have at least %d characters!"),
    USER_NOT_REGISTERED("User could not be registered!");

    private final String template;

    EErrorMessage(String template) {
        this.template = template;
    }

    public String message(Object... args) {
        return template.formatted(args);
    }
}
