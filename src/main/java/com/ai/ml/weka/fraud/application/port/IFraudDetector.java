package com.ai.ml.weka.fraud.application.port;

import com.ai.ml.weka.fraud.domain.model.Transaction;

public interface IFraudDetector {
    void train();
    boolean isReady();
    boolean detectFraud(Transaction transaction);
}
