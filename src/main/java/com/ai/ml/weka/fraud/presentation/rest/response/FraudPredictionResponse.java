package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Fraud analysis result")
public record FraudPredictionResponse(
        @Schema(description = "Analyzed amount", example = "5000.00")
        double amount,

        @Schema(description = "Analyzed origin", example = "INTERNATIONAL")
        EOrigin origin,

        @Schema(description = "Whether the transaction was classified as fraud", example = "true")
        boolean isFraud
) {
}
