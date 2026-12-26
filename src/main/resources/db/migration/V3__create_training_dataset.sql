CREATE TABLE training_dataset (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source      VARCHAR(255) NOT NULL,
    checksum    VARCHAR(64)  NOT NULL,
    imported_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_training_dataset_checksum UNIQUE (checksum)
);

CREATE TABLE training_example (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    dataset_id BIGINT           NOT NULL,
    amount     DOUBLE PRECISION NOT NULL CHECK (amount >= 0),
    origin     VARCHAR(20)      NOT NULL,
    is_fraud   BOOLEAN          NOT NULL,
    CONSTRAINT fk_training_example_dataset
        FOREIGN KEY (dataset_id) REFERENCES training_dataset (id) ON DELETE CASCADE,
    CONSTRAINT fk_training_example_origin
        FOREIGN KEY (origin) REFERENCES transaction_origin (code)
);

CREATE INDEX idx_training_example_dataset_id ON training_example (dataset_id);
