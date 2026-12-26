CREATE TABLE transaction_origin (
    code        VARCHAR(20)  PRIMARY KEY,
    description VARCHAR(100) NOT NULL
);

INSERT INTO transaction_origin (code, description)
VALUES ('DOMESTIC', 'Transaction made in the home country'),
       ('INTERNATIONAL', 'Transaction made abroad');

ALTER TABLE fraud_analysis
    ADD CONSTRAINT fk_fraud_analysis_origin
        FOREIGN KEY (origin) REFERENCES transaction_origin (code);
