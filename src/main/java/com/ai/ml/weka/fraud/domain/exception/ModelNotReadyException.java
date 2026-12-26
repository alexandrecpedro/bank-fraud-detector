package com.ai.ml.weka.fraud.domain.exception;

public class ModelNotReadyException extends RuntimeException {
    public ModelNotReadyException(String message) {
        super(message);
    }
}
