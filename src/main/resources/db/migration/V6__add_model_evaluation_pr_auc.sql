ALTER TABLE model_evaluation
    ADD COLUMN pr_auc          DOUBLE PRECISION CHECK (pr_auc BETWEEN 0 AND 1),
    ADD COLUMN baseline_pr_auc DOUBLE PRECISION CHECK (baseline_pr_auc BETWEEN 0 AND 1);
