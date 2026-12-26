package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.IModelEvaluator;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "ModelEvaluation", description = "Quality metrics of the classification model")
@RestController
@RequestMapping("/api/v1/fraud/model")
public class ModelEvaluationController {

    private final IModelEvaluator modelEvaluator;

    public ModelEvaluationController(IModelEvaluator modelEvaluator) {
        this.modelEvaluator = modelEvaluator;
    }

    @Operation(summary = "Evaluate the model using cross-validation")
    @GetMapping("/evaluation")
    public ModelEvaluation evaluate() {
        return this.modelEvaluator.evaluate();
    }
}
