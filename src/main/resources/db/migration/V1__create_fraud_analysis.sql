CREATE TABLE fraud_analysis (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    amount      DOUBLE PRECISION NOT NULL CHECK (amount >= 0),
    origin      VARCHAR(20)      NOT NULL,
    is_fraud    BOOLEAN          NOT NULL,
    analyzed_at TIMESTAMPTZ      NOT NULL
);

CREATE INDEX idx_fraud_analysis_analyzed_at ON fraud_analysis (analyzed_at DESC);
