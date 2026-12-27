package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.Transaction;

public interface IFraudDetector {
    void train();
    boolean isReady();

    /** Probability, from 0 to 1, that the model assigns to the transaction being fraud. */
    double fraudProbability(Transaction transaction);
}
