package com.ai.ml.weka.fraud.application.port.in;

/** Produces the fraud report document from the stored data. */
public interface IFraudReportQuery {
    byte[] generateReport();
}
