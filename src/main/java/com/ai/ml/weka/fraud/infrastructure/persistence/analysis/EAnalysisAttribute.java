package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

public enum EAnalysisAttribute {
    ID("id"),
    AMOUNT("amount"),
    ORIGIN("origin"),
    IS_FRAUD("isFraud"),
    ANALYZED_AT("analyzedAt");

    private final String label;

    EAnalysisAttribute(String label) {
        this.label = label;
    }

    String getLabel() {
        return label;
    }
}
