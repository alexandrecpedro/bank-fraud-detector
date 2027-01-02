package com.ai.ml.weka.fraud.domain.exception;

/**
 * Standard error messages. They tell the caller as little as possible about the rules behind them.
 */
public enum EErrorMessage {
    ACCESS_DENIED("Access denied!"),
    ANALYSIS_NOT_FOUND("Analysis not found: %s!"),
    AUTHENTICATION_REQUIRED("Authentication is required!"),
    EMAIL_NOT_CHANGED("Email could not be changed!"),
    INVALID_AMOUNT_RANGE("Minimum amount cannot be greater than maximum amount!"),
    INVALID_CREDENTIALS("Invalid credentials!"),
    INVALID_DATE_RANGE("Start date cannot be after end date!"),
    INVALID_EMAIL("Invalid email!"),
    INVALID_MOBILE("Invalid mobile!"),
    INVALID_NAME("Invalid name!"),
    INVALID_PASSWORD("Invalid password!"),
    INVALID_REQUEST("Invalid request!"),
    INVALID_USERNAME("Invalid username!"),
    INVALID_VALUE("Invalid value!"),
    MODEL_EVALUATION_FAILED("The model could not be evaluated!"),
    MODEL_EVALUATION_NOT_FOUND("Model evaluation not found: %s!"),
    MODEL_NOT_READY("The model should be trained before detecting fraud!"),
    MODEL_TRAINING_FAILED("The model could not be trained!"),
    NO_MODEL_EVALUATION("No model evaluation has been saved yet!"),
    OPERATION_NOT_ALLOWED("Operation not allowed!"),
    PAGE_OUT_OF_RANGE("%s must be between 1 and %d!"),
    REPORT_GENERATION_FAILED("The report could not be generated!"),
    SERVICE_NOT_READY("The service is not ready! Try again later!"),
    SERVICE_UNAVAILABLE("The service is temporarily unavailable! Try again later!"),
    SHORT_PASSWORD("Password must have at least %d characters!"),
    TOO_MANY_REQUESTS("Too many requests!"),
    TRAINING_IN_PROGRESS("A model training is already in progress!"),
    TRANSACTION_ANALYSIS_FAILED("The transaction could not be analyzed!"),
    TRANSACTION_CLASSIFICATION_FAILED("The transaction could not be classified!"),
    UNEXPECTED_ERROR("Unexpected error!"),
    USER_NOT_REGISTERED("User could not be registered!");

    private final String template;

    EErrorMessage(String template) {
        this.template = template;
    }

    public String message(Object... args) {
        return template.formatted(args);
    }
}
