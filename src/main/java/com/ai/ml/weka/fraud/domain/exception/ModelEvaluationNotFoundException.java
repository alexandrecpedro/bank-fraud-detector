package com.ai.ml.weka.fraud.domain.exception;

public class ModelEvaluationNotFoundException extends RuntimeException {
    public ModelEvaluationNotFoundException() {
        super(EErrorMessage.NO_MODEL_EVALUATION.message());
    }

    public ModelEvaluationNotFoundException(long id) {
        super(EErrorMessage.MODEL_EVALUATION_NOT_FOUND.message(id));
    }
}
