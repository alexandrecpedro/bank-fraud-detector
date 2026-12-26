package com.ai.ml.weka.fraud.domain.model.analysis;

import java.util.List;
import java.util.Optional;

/** Outcome of a fraud analysis: no reasons means the transaction is legitimate. */
public record FraudVerdict(List<EFraudReason> reasons, double fraudProbability) {
    public FraudVerdict {
        reasons = List.copyOf(reasons);
        Optional.of(fraudProbability)
            .filter(probability -> probability >= 0 && probability <= 1)
            .orElseThrow(() -> new IllegalArgumentException(
                "The fraud probability must be between 0 and 1!"));
    }

    public boolean isFraud() {
        return !this.reasons.isEmpty();
    }
}
