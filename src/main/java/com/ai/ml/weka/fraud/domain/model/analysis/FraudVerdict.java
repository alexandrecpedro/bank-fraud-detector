package com.ai.ml.weka.fraud.domain.model.analysis;

import java.util.List;

/** Outcome of a fraud analysis: no reasons means the transaction is legitimate. */
public record FraudVerdict(List<EFraudReason> reasons) {
    public FraudVerdict {
        reasons = List.copyOf(reasons);
    }

    public boolean isFraud() {
        return !this.reasons.isEmpty();
    }
}
