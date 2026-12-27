package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.ModelEvaluationService;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "ModelEvaluation", description = "Quality metrics of the classification model")
@RestController
@RequestMapping("/api/v1/fraud/model")
public class ModelEvaluationController {

    private final ModelEvaluationService modelEvaluationService;

    public ModelEvaluationController(ModelEvaluationService modelEvaluationService) {
        this.modelEvaluationService = modelEvaluationService;
    }

    @Operation(summary = "Find the latest saved model evaluation")
    @ApiResponse(responseCode = "200", description = "Latest model evaluation", useReturnTypeSchema = true)
    @ProblemResponses.NotFound
    @ProblemResponses.Unavailable
    @GetMapping(path = "/evaluation")
    public ModelEvaluationSnapshot findLatest() {
        return this.modelEvaluationService.findLatest();
    }
}
