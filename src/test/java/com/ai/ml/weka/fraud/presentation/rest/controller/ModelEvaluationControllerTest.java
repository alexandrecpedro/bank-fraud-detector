package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.ModelEvaluationService;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ModelEvaluationControllerTest {
    private static final String PATH = "/api/v1/fraud/model/evaluation";

    private final ModelEvaluationService modelEvaluationService = mock(ModelEvaluationService.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new ModelEvaluationController(this.modelEvaluationService))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();

    @Test
    void returnsTheLatestSavedEvaluation() throws Exception {
        ModelEvaluation modelEvaluation = new ModelEvaluation(20, 10, 0.9, 0.5, 0.8, 0.7, 0.75, 7, 2, 8, 3);
        when(this.modelEvaluationService.findLatest())
            .thenReturn(new ModelEvaluationSnapshot(7L, Instant.parse("2026-01-15T10:30:00Z"), modelEvaluation));

        this.mockMvc.perform(get(PATH))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.evaluatedAt").value("2026-01-15T10:30:00Z"))
            .andExpect(jsonPath("$.modelEvaluation.totalExamples").value(20))
            .andExpect(jsonPath("$.modelEvaluation.accuracy").value(0.9))
            .andExpect(jsonPath("$.modelEvaluation.baselineAccuracy").value(0.5));
    }

    @Test
    void reportsNotFoundWhenNoEvaluationWasSaved() throws Exception {
        when(this.modelEvaluationService.findLatest()).thenThrow(new ModelEvaluationNotFoundException());

        this.mockMvc.perform(get(PATH))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("No model evaluation has been saved yet!"));
    }
}
