package com.ai.ml.weka.fraud.domain.model.analysis;

import com.ai.ml.weka.fraud.domain.model.Transaction;

import java.time.Instant;
import java.util.Objects;

public record FraudAnalysis(Long id, Transaction transaction, boolean isFraud, Instant analyzedAt) {
    public FraudAnalysis {
        Objects.requireNonNull(transaction, "Transaction is required!");
        Objects.requireNonNull(analyzedAt, "Analysis date is required!");
    }

    /** A new analysis, not stored yet. */
    public FraudAnalysis(Transaction transaction, boolean isFraud, Instant analyzedAt) {
        this(null, transaction, isFraud, analyzedAt);
    }
}
