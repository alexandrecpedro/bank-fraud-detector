package com.ai.ml.weka.fraud.presentation.rest.request;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(description = "Transaction to be analyzed")
public record TransactionRequest(
        @Schema(description = "Transaction amount", example = "5000.00")
        @NotNull @PositiveOrZero Double amount,

        @Schema(description = "Transaction origin", example = "INTERNATIONAL")
        @NotNull EOrigin origin
) {
    public Transaction toTransaction() {
        return new Transaction(amount, origin);
    }
}
