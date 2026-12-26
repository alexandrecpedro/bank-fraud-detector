package com.ai.ml.weka.fraud.domain.model.analysis;

import com.ai.ml.weka.fraud.domain.model.Transaction;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A fraud analysis of a transaction. Analyses made before the verdict was stored
 * have no probability and no reasons.
 */
public record FraudAnalysis(
    Long id,
    Transaction transaction,
    boolean isFraud,
    Instant analyzedAt,
    Double fraudProbability,
    List<EFraudReason> reasons
) {
    public FraudAnalysis {
        Objects.requireNonNull(transaction, "Transaction is required!");
        Objects.requireNonNull(analyzedAt, "Analysis date is required!");
        reasons = List.copyOf(reasons);
        Optional.ofNullable(fraudProbability)
            .filter(probability -> !(probability >= 0 && probability <= 1))
            .ifPresent(probability -> {
                throw new IllegalArgumentException("The fraud probability must be between 0 and 1!");
            });
    }

    /** A stored analysis without verdict details. */
    public FraudAnalysis(Long id, Transaction transaction, boolean isFraud, Instant analyzedAt) {
        this(id, transaction, isFraud, analyzedAt, null, List.of());
    }

    /** A new analysis, not stored yet, without verdict details. */
    public FraudAnalysis(Transaction transaction, boolean isFraud, Instant analyzedAt) {
        this(null, transaction, isFraud, analyzedAt);
    }

    /** A new analysis, not stored yet, with the outcome of the verdict. */
    public static FraudAnalysis of(Transaction transaction, FraudVerdict verdict, Instant analyzedAt) {
        return new FraudAnalysis(
            null, transaction, verdict.isFraud(), analyzedAt,
            verdict.fraudProbability(), verdict.reasons());
    }
}
