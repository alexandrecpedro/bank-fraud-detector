package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudVerdict;

/** Classifies a transaction and records the analysis. */
public interface IFraudAnalyzer {
    FraudVerdict analyze(Transaction transaction);
}
