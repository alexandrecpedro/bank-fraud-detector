package com.ai.ml.weka.fraud.domain.exception;

public class ModelEvaluationNotFoundException extends RuntimeException {
    private static final String NONE_SAVED_MESSAGE = "No model evaluation has been saved yet!";
    private static final String NOT_FOUND_MESSAGE = "Model evaluation not found: ";

    public ModelEvaluationNotFoundException() {
        super(NONE_SAVED_MESSAGE);
    }

    public ModelEvaluationNotFoundException(long id) {
        super(NOT_FOUND_MESSAGE + id);
    }
}
