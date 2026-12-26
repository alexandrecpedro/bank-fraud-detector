package com.ai.ml.weka.fraud.domain.model.training;

import java.time.Instant;
import java.util.Objects;

public record ModelEvaluationSnapshot(Instant evaluatedAt, ModelEvaluation evaluation) {

    public ModelEvaluationSnapshot {
        Objects.requireNonNull(evaluatedAt, "evaluatedAt is required");
        Objects.requireNonNull(evaluation, "evaluation is required");
    }
}
