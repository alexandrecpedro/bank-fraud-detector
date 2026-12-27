package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.application.port.in.IModelTrainer;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

public class ModelTrainingRunnerTest {
    private final IModelTrainer modelTrainer = mock(IModelTrainer.class);
    private final ModelTrainingRunner modelTrainingRunner = new ModelTrainingRunner(this.modelTrainer);

    @Test
    void startsTheTrainingOnStartup() {
        this.modelTrainingRunner.run(new DefaultApplicationArguments());

        verify(this.modelTrainer).startTraining();
    }

    @Test
    void keepsStartingWhenATrainingIsAlreadyRunning() {
        doThrow(new TrainingInProgressException())
            .when(this.modelTrainer).startTraining();

        assertThatCode(() -> this.modelTrainingRunner.run(new DefaultApplicationArguments()))
            .doesNotThrowAnyException();
    }
}
