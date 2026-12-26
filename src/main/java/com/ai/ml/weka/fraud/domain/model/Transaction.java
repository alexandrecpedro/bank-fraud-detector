package com.ai.ml.weka.fraud.domain.model;

import java.util.Objects;

public record Transaction(double amount, EOrigin origin) {
    public Transaction {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Amount cannot be negative!");
        }
        Objects.requireNonNull(origin, "Origin is required!");
    }
}
