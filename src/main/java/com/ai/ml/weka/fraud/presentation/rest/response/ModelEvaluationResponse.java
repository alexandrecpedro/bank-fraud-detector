package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Stored model evaluation")
public record ModelEvaluationResponse(
    @Schema(description = "Evaluation identifier", example = "1")
    Long id,

    @Schema(description = "When the model was evaluated (UTC)")
    Instant evaluatedAt,

    @Schema(description = "Quality metrics of the model")
    ModelEvaluation modelEvaluation) {

    public static ModelEvaluationResponse fromDomain(ModelEvaluationSnapshot snapshot) {
        return new ModelEvaluationResponse(
            snapshot.id(),
            snapshot.evaluatedAt(),
            snapshot.modelEvaluation()
        );
    }
}
