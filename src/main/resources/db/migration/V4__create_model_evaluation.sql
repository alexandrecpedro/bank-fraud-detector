CREATE TABLE model_evaluation (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    evaluated_at      TIMESTAMPTZ NOT NULL,
    total_examples    INTEGER     NOT NULL CHECK (total_examples >= 0),
    folds             INTEGER     NOT NULL CHECK (folds >= 0),
    accuracy          DOUBLE PRECISION CHECK (accuracy BETWEEN 0 AND 1),
    baseline_accuracy DOUBLE PRECISION CHECK (baseline_accuracy BETWEEN 0 AND 1),
    precision_score   DOUBLE PRECISION CHECK (precision_score BETWEEN 0 AND 1),
    recall_score      DOUBLE PRECISION CHECK (recall_score BETWEEN 0 AND 1),
    f1_score          DOUBLE PRECISION CHECK (f1_score BETWEEN 0 AND 1),
    true_positives    INTEGER     NOT NULL CHECK (true_positives >= 0),
    false_positives   INTEGER     NOT NULL CHECK (false_positives >= 0),
    true_negatives    INTEGER     NOT NULL CHECK (true_negatives >= 0),
    false_negatives   INTEGER     NOT NULL CHECK (false_negatives >= 0)
);

CREATE INDEX idx_model_evaluation_evaluated_at ON model_evaluation (evaluated_at DESC);
