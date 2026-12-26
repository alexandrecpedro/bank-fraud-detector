package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudVerdict;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Fraud analysis result")
public record FraudPredictionResponse(
    @Schema(description = "Analyzed amount", example = "5000.00")
    double amount,

    @Schema(description = "Analyzed origin", example = "INTERNATIONAL")
    EOrigin origin,

    @Schema(description = "Whether the transaction was classified as fraud", example = "true")
    boolean isFraud,

    @Schema(description = "Why the transaction was flagged; empty when it is legitimate", example = "[\"MODEL\"]")
    List<EFraudReason> reasons
) {
    public static FraudPredictionResponse from(Transaction transaction, FraudVerdict verdict) {
        return new FraudPredictionResponse(
            transaction.amount(), transaction.origin(), verdict.isFraud(), verdict.reasons());
    }
}
