package com.ai.ml.weka.fraud.domain.rule;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;

import java.util.EnumSet;
import java.util.Map;
import java.util.function.Predicate;

/** Flags amounts above the limit configured for the transaction origin. */
public class AmountLimitRule implements IFraudRule {
    /** Error message mapped to the condition the limits must satisfy. */
    private static final Map<String, Predicate<Map<EOrigin, Double>>> VALIDATIONS = Map.of(
        "Every origin needs an amount limit!",
        amountLimits -> amountLimits.keySet().containsAll(EnumSet.allOf(EOrigin.class)),
        "Amount limits must be positive numbers!",
        amountLimits -> amountLimits.values().stream().allMatch(limit -> Double.isFinite(limit) && limit > 0));

    private final Map<EOrigin, Double> amountLimits;

    public AmountLimitRule(Map<EOrigin, Double> amountLimits) {
        this.amountLimits = Map.copyOf(amountLimits);
        VALIDATIONS.entrySet().stream()
            .filter(validation -> !validation.getValue().test(this.amountLimits))
            .findFirst()
            .ifPresent(validation -> {
                throw new IllegalArgumentException(validation.getKey());
            });
    }

    @Override
    public EFraudReason reason() {
        return EFraudReason.AMOUNT_ABOVE_LIMIT;
    }

    @Override
    public boolean matches(Transaction transaction) {
        return transaction.amount() > this.amountLimits.get(transaction.origin());
    }
}
