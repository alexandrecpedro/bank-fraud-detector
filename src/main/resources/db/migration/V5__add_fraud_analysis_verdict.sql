ALTER TABLE fraud_analysis
    ADD COLUMN fraud_probability DOUBLE PRECISION
        CHECK (fraud_probability BETWEEN 0 AND 1);

CREATE TABLE fraud_analysis_reason (
    analysis_id BIGINT      NOT NULL,
    reason      VARCHAR(40) NOT NULL,
    CONSTRAINT pk_fraud_analysis_reason PRIMARY KEY (analysis_id, reason),
    CONSTRAINT fk_fraud_analysis_reason_analysis
        FOREIGN KEY (analysis_id) REFERENCES fraud_analysis (id) ON DELETE CASCADE
);
