package com.ai.ml.weka.fraud.domain.model.analysis;

/** Why a transaction was flagged. The names are part of the API contract. */
public enum EFraudReason {
    MODEL,
    AMOUNT_ABOVE_LIMIT,
    CARD_TESTING
}
