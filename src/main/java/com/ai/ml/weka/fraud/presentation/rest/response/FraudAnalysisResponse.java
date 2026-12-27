package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.EOrigin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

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
    Instant analyzedAt,

    @Schema(description = "Fraud probability given by the model; null for analyses stored without it",
        example = "0.92", nullable = true)
    Double fraudProbability,

    @Schema(description = "Why the transaction was classified as fraud; empty when legitimate "
        + "or for analyses stored without it")
    List<EFraudReason> reasons) {

    public static FraudAnalysisResponse fromDomain(FraudAnalysis analysis) {
        return new FraudAnalysisResponse(
            analysis.id(),
            analysis.transaction().amount(),
            analysis.transaction().origin(),
            analysis.isFraud(),
            analysis.analyzedAt(),
            analysis.fraudProbability(),
            analysis.reasons()
        );
    }
}
