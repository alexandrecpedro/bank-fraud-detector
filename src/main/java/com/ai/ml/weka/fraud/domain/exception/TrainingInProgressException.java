package com.ai.ml.weka.fraud.domain.exception;

public class TrainingInProgressException extends RuntimeException {
    public TrainingInProgressException() {
        super(EErrorMessage.TRAINING_IN_PROGRESS.message());
    }
}
