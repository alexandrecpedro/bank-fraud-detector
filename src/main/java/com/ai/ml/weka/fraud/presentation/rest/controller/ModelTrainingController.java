package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.ModelTrainingService;
import com.ai.ml.weka.fraud.presentation.rest.documentation.ProblemResponses;
import com.ai.ml.weka.fraud.presentation.rest.response.ModelTrainingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "ModelTraining", description = "Training of the classification model")
@RestController
@RequestMapping(path = ModelTrainingController.PATH)
public class ModelTrainingController {
    static final String PATH = "/api/v1/fraud/model/training";

    private final ModelTrainingService modelTrainingService;

    public ModelTrainingController(ModelTrainingService modelTrainingService) {
        this.modelTrainingService = modelTrainingService;
    }

    @Operation(summary = "Start a model training in background")
    @ApiResponse(responseCode = "202", description = "Training accepted", useReturnTypeSchema = true)
    @ProblemResponses.Conflict
    @PostMapping
    public ResponseEntity<ModelTrainingResponse> startTraining() {
        this.modelTrainingService.startTraining();
        return ResponseEntity.accepted()
            .location(URI.create(PATH))
            .body(currentStatus());
    }

    @Operation(summary = "Get the state of the latest training")
    @ApiResponse(responseCode = "200", description = "State of the latest training", useReturnTypeSchema = true)
    @GetMapping
    public ModelTrainingResponse getTrainingStatus() {
        return currentStatus();
    }

    private ModelTrainingResponse currentStatus() {
        return new ModelTrainingResponse(this.modelTrainingService.getTrainingStatus());
    }
}
