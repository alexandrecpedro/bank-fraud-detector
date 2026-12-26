package com.ai.ml.weka.fraud.domain.model.analysis;

import java.util.Optional;

/** Minimum probability for the model to flag a transaction as fraud. */
public record FraudThreshold(double value) {
    public FraudThreshold {
        Optional.of(value)
            .filter(threshold -> threshold > 0 && threshold <= 1)
            .orElseThrow(() -> new IllegalArgumentException(
                "The fraud threshold must be greater than 0 and at most 1!"));
    }

    public boolean isReachedBy(double probability) {
        return probability >= this.value;
    }
}
