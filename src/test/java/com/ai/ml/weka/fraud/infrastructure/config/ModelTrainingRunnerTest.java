package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.application.service.ModelTrainingService;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

public class ModelTrainingRunnerTest {
    private final ModelTrainingService modelTrainingService = mock(ModelTrainingService.class);
    private final ModelTrainingRunner modelTrainingRunner = new ModelTrainingRunner(this.modelTrainingService);

    @Test
    void startsTheTrainingOnStartup() {
        this.modelTrainingRunner.run(new DefaultApplicationArguments());

        verify(this.modelTrainingService).startTraining();
    }

    @Test
    void keepsStartingWhenATrainingIsAlreadyRunning() {
        doThrow(new TrainingInProgressException())
            .when(this.modelTrainingService).startTraining();

        assertThatCode(() -> this.modelTrainingRunner.run(new DefaultApplicationArguments()))
            .doesNotThrowAnyException();
    }
}
