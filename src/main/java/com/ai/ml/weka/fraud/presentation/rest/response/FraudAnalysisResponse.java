package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.EOrigin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Stored fraud analysis")
public record FraudAnalysisResponse(
        @Schema(description = "Analysis identifier", example = "1")
        Long id,

        @Schema(description = "Analyzed amount", example = "5000.00")
        double amount,

        @Schema(description = "Analyzed origin", example = "INTERNATIONAL")
        EOrigin origin,

        @Schema(description = "Whether the transaction was classified as fraud", example = "true")
        boolean isFraud,

        @Schema(description = "When the analysis was performed (UTC)")
        Instant analyzedAt) {

    public static FraudAnalysisResponse fromDomain(FraudAnalysis analysis) {
        return new FraudAnalysisResponse(
            analysis.id(),
            analysis.transaction().amount(),
            analysis.transaction().origin(),
            analysis.isFraud(),
            analysis.analyzedAt()
        );
    }
}
