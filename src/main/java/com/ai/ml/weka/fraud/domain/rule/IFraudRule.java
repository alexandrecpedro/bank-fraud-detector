package com.ai.ml.weka.fraud.domain.rule;

import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;

/** A business rule that flags a transaction, alongside the model. */
public interface IFraudRule {
    /** Reason reported when the rule matches. */
    EFraudReason reason();

    boolean matches(Transaction transaction);
}
