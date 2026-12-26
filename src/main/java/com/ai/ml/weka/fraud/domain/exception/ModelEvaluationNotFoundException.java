package com.ai.ml.weka.fraud.domain.exception;

public class ModelEvaluationNotFoundException extends RuntimeException {
    public ModelEvaluationNotFoundException() {
        super("No model evaluation has been saved yet!");
    }
}
