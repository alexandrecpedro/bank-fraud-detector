package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.service.ModelTrainingService;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class ModelTrainingControllerTest {
    private static final String PATH = "/api/v1/fraud/model/training";

    private final ModelTrainingService modelTrainingService = mock(ModelTrainingService.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new ModelTrainingController(this.modelTrainingService))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();

    @Test
    void acceptsATrainingRequest() throws Exception {
        when(this.modelTrainingService.getTrainingStatus()).thenReturn(ETrainingStatus.TRAINING);

        this.mockMvc.perform(post(PATH))
            .andExpect(status().isAccepted())
            .andExpect(header().string("Location", PATH))
            .andExpect(jsonPath("$.status").value("TRAINING"));

        verify(this.modelTrainingService).startTraining();
    }

    @Test
    void reportsConflictWhileATrainingIsRunning() throws Exception {
        doThrow(new TrainingInProgressException()).when(this.modelTrainingService).startTraining();

        this.mockMvc.perform(post(PATH))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("A model training is already in progress!"));
    }

    @Test
    void returnsTheTrainingStatus() throws Exception {
        when(this.modelTrainingService.getTrainingStatus()).thenReturn(ETrainingStatus.READY);

        this.mockMvc.perform(get(PATH))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("READY"));
    }
}
