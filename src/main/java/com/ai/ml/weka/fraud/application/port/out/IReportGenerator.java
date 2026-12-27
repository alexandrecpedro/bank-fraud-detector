package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.report.FraudReport;

/** Renders a fraud report as a document. */
public interface IReportGenerator {
    byte[] generateReport(FraudReport fraudReport);
}
