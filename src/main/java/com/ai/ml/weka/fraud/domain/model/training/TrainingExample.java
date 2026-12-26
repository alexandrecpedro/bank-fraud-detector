package com.ai.ml.weka.fraud.domain.model.training;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;

import java.util.Objects;

public record TrainingExample(Transaction transaction, boolean isFraud) {
    public TrainingExample {
        Objects.requireNonNull(transaction, "Transaction is required!");
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Double amount;
        private EOrigin origin;
        private Boolean isFraud;

        public Builder withAmount(double amount) {
            this.amount = amount;
            return this;
        }

        public Builder withOrigin(EOrigin origin) {
            this.origin = origin;
            return this;
        }

        public Builder withFraud(boolean isFraud) {
            this.isFraud = isFraud;
            return this;
        }

        public TrainingExample build() {
            Objects.requireNonNull(amount, "Amount is required!");
            Objects.requireNonNull(isFraud, "Fraud is required!");
            return new TrainingExample(
              new Transaction(amount, origin), isFraud
            );
        }
    }
}
