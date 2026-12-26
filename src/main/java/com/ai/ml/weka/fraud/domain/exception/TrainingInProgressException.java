package com.ai.ml.weka.fraud.domain.exception;

public class TrainingInProgressException extends RuntimeException {
    public TrainingInProgressException() {
        super("A model training is already in progress!");
    }
}
