package com.ai.ml.weka.fraud.domain.exception;

public class EmailNotChangedException extends RuntimeException {
    public EmailNotChangedException() {
        super(EErrorMessage.EMAIL_NOT_CHANGED.message());
    }
}
