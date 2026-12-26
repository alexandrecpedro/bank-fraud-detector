package com.ai.ml.weka.fraud.infrastructure.weka;

public enum EDatasetAttribute {
    AMOUNT("amount"),
    ORIGIN("origin"),
    IS_FRAUD("isFraud");

    private final String label;

    EDatasetAttribute(String label) {
        this.label = label;
    }

    public String getLabel() {
        return this.label;
    }
}
