package com.ai.ml.weka.fraud.infrastructure.weka;

import java.util.Arrays;

public enum EFraudLabel {
    NOT_FRAUD ("no", false),
    FRAUD ("yes", true);

    private final String label;
    private final boolean isFraud;

    EFraudLabel(String label, boolean isFraud) {
        this.label = label;
        this.isFraud = isFraud;
    }

    public String getLabel() {
        return this.label;
    }

    public boolean getIsFraud() {
        return this.isFraud;
    }

    public static EFraudLabel of(boolean isFraud) {
        return isFraud ? FRAUD : NOT_FRAUD;
    }

    public static EFraudLabel fromLabel(String label) {
        return Arrays.stream(values())
            .filter(value -> value.label.equals(label))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown fraud label: " + label));
    }
}
