package com.ai.ml.weka.fraud.domain.model.report;

import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Everything a report shows, independent of the output format. */
public record FraudReport(
    Instant generatedAt,
    ModelEvaluationSnapshot modelEvaluationSnapshot,
    long totalAnalyses,
    long totalFrauds,
    List<FraudAnalysis> recentAnalyses) {

    public FraudReport {
        Objects.requireNonNull(generatedAt, "Generation date is required!");
        Objects.requireNonNull(modelEvaluationSnapshot, "Model evaluation is required!");
        Optional.of(totalFrauds)
            .filter(frauds -> frauds >= 0 && frauds <= totalAnalyses)
            .orElseThrow(() -> new IllegalArgumentException("Total of frauds must be between zero and the total of analyses!"));
        recentAnalyses = List.copyOf(recentAnalyses);
    }
}
