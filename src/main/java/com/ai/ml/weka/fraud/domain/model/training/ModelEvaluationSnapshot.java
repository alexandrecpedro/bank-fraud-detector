package com.ai.ml.weka.fraud.domain.model.training;

import java.time.Instant;
import java.util.Objects;

/** The evaluation of the model at a point in time. The id is null until it is stored. */
public record ModelEvaluationSnapshot(Long id, Instant evaluatedAt, ModelEvaluation modelEvaluation) {

    public ModelEvaluationSnapshot {
        Objects.requireNonNull(evaluatedAt, "evaluatedAt is required!");
        Objects.requireNonNull(modelEvaluation, "modelEvaluation is required!");
    }

    /** A new evaluation, not stored yet. */
    public ModelEvaluationSnapshot(Instant evaluatedAt, ModelEvaluation modelEvaluation) {
        this(null, evaluatedAt, modelEvaluation);
    }
}
