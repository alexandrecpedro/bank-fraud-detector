package com.ai.ml.weka.fraud.domain.rule;

import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;

import java.util.Optional;

/** Flags very low amounts, typically used to check whether a stolen card works. */
public class CardTestingRule implements IFraudRule {
    private final double maxSuspiciousAmount;

    public CardTestingRule(double maxSuspiciousAmount) {
        this.maxSuspiciousAmount = Optional.of(maxSuspiciousAmount)
            .filter(suspiciousAmount -> Double.isFinite(suspiciousAmount) && suspiciousAmount > 0)
            .orElseThrow(() -> new IllegalArgumentException("Card testing amount must be a positive number!"));
    }

    @Override
    public EFraudReason reason() {
        return EFraudReason.CARD_TESTING;
    }

    @Override
    public boolean matches(Transaction transaction) {
        return transaction.amount() <= this.maxSuspiciousAmount;
    }
}
