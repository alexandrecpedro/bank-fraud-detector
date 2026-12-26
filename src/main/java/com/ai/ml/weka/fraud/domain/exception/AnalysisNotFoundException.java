package com.ai.ml.weka.fraud.domain.exception;

public class AnalysisNotFoundException extends RuntimeException {
    public AnalysisNotFoundException(long id) {
        super("Analysis not found: " + id);
    }
}
