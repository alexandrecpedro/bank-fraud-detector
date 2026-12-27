package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.ModelEvaluationService;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import com.ai.ml.weka.fraud.presentation.rest.request.PageWindowRequest;
import com.ai.ml.weka.fraud.presentation.rest.response.ModelEvaluationResponse;
import com.ai.ml.weka.fraud.presentation.rest.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    public ModelEvaluationResponse findLatest() {
        return ModelEvaluationResponse.fromDomain(this.modelEvaluationService.findLatest());
    }

    @Operation(summary = "List the saved model evaluations, newest first")
    @ApiResponse(responseCode = "200", description = "Page of model evaluations", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.Unavailable
    @GetMapping(path = "/evaluations")
    public PagedResponse<ModelEvaluationResponse> findAll(@Valid @ParameterObject PageWindowRequest request) {
        return PagedResponse.fromDomain(
            this.modelEvaluationService.findAll(request.toPageWindow()),
            ModelEvaluationResponse::fromDomain
        );
    }

    @Operation(summary = "Find a saved model evaluation by id")
    @ApiResponse(responseCode = "200", description = "Model evaluation", useReturnTypeSchema = true)
    @ProblemResponses.BadRequest
    @ProblemResponses.NotFound
    @ProblemResponses.Unavailable
    @GetMapping(path = "/evaluations/{id}")
    public ModelEvaluationResponse findById(@PathVariable long id) {
        return ModelEvaluationResponse.fromDomain(this.modelEvaluationService.findById(id));
    }
}
