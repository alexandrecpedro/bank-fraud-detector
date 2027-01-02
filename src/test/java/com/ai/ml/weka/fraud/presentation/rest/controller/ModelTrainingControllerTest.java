package com.ai.ml.weka.fraud.presentation.rest.controller;

import com.ai.ml.weka.fraud.application.port.in.IModelTrainer;
import com.ai.ml.weka.fraud.application.port.in.IModelTrainingStatusQuery;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;
import com.ai.ml.weka.fraud.presentation.rest.exception.ApiExceptionHandler;
import com.ai.ml.weka.fraud.presentation.rest.security.ApiPaths;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class ModelTrainingControllerTest {
    private static final String PATH = ApiPaths.TRAINING;

    private final IModelTrainer modelTrainer = mock(IModelTrainer.class);
    private final IModelTrainingStatusQuery modelTrainingStatusQuery = mock(IModelTrainingStatusQuery.class);
    private final MockMvc mockMvc = MockMvcBuilders
        .standaloneSetup(new ModelTrainingController(this.modelTrainer, this.modelTrainingStatusQuery))
        .setControllerAdvice(new ApiExceptionHandler())
        .build();

    @Test
    void acceptsATrainingRequest() throws Exception {
        when(this.modelTrainingStatusQuery.getTrainingStatus()).thenReturn(ETrainingStatus.TRAINING);

        this.mockMvc.perform(post(PATH))
            .andExpect(status().isAccepted())
            .andExpect(header().string("Location", PATH))
            .andExpect(jsonPath("$.status").value("TRAINING"));

        verify(this.modelTrainer).startTraining();
    }

    @Test
    void reportsConflictWhileATrainingIsRunning() throws Exception {
        doThrow(new TrainingInProgressException()).when(this.modelTrainer).startTraining();

        this.mockMvc.perform(post(PATH))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value(EErrorMessage.TRAINING_IN_PROGRESS.message()));
    }

    @Test
    void returnsTheTrainingStatus() throws Exception {
        when(this.modelTrainingStatusQuery.getTrainingStatus()).thenReturn(ETrainingStatus.READY);

        this.mockMvc.perform(get(PATH))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("READY"));
    }
}
