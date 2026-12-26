package com.ai.ml.weka.fraud.domain.model.training;

public record ModelEvaluation(
    int totalExamples,
    int folds,
    Double accuracy,
    Double baselineAccuracy,
    Double precision,
    Double recall,
    Double f1Score,
    int truePositives,
    int falsePositives,
    int trueNegatives,
    int falseNegatives) {
}
