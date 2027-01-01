package com.ai.ml.weka.fraud.domain.exception;

public class AnalysisNotFoundException extends RuntimeException {
    public AnalysisNotFoundException(long id) {
        super(EErrorMessage.ANALYSIS_NOT_FOUND.message(id));
    }
}
