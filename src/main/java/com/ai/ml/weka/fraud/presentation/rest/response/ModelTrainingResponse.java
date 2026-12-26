package com.ai.ml.weka.fraud.presentation.rest.response;

import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Model training state")
public record ModelTrainingResponse(
    @Schema(description = "State of the latest training", example = "TRAINING")
    ETrainingStatus status
) {
}
