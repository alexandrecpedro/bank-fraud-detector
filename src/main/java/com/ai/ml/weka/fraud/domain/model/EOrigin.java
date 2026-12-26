package com.ai.ml.weka.fraud.domain.model;

import java.util.Arrays;

public enum EOrigin {
    INTERNATIONAL("international"),
    DOMESTIC("domestic");

    private final String label;

    EOrigin(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static EOrigin fromLabel(String label) {
        return Arrays.stream(values())
            .filter(origin -> origin.label.equals(label))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown origin: " + label));
    }
}
