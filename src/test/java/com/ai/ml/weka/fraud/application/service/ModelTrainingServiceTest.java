package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IFraudDetector;
import com.ai.ml.weka.fraud.application.port.in.IModelEvaluationRecorder;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

public class ModelTrainingServiceTest {
    private final IFraudDetector fraudDetector = mock(IFraudDetector.class);
    private final IModelEvaluationRecorder modelEvaluationRecorder = mock(IModelEvaluationRecorder.class);
    private final List<Runnable> scheduledTasks = new ArrayList<>();
    private final ModelTrainingService modelTrainingService =
        new ModelTrainingService(this.fraudDetector, this.modelEvaluationRecorder, this.scheduledTasks::add);

    @Test
    void startsAsNotTrained() {
        assertThat(this.modelTrainingService.getTrainingStatus()).isEqualTo(ETrainingStatus.NOT_TRAINED);
    }

    @Test
    void trainsInBackground() {
        this.modelTrainingService.startTraining();

        assertThat(this.modelTrainingService.getTrainingStatus()).isEqualTo(ETrainingStatus.TRAINING);
        verifyNoInteractions(this.fraudDetector, this.modelEvaluationRecorder);

        runScheduledTask();

        assertThat(this.modelTrainingService.getTrainingStatus()).isEqualTo(ETrainingStatus.READY);
    }

    @Test
    void evaluatesTheModelAfterTrainingIt() {
        this.modelTrainingService.startTraining();
        runScheduledTask();

        var inOrder = inOrder(this.fraudDetector, this.modelEvaluationRecorder);
        inOrder.verify(this.fraudDetector).train();
        inOrder.verify(this.modelEvaluationRecorder).evaluateAndSave();
    }

    @Test
    void staysReadyWhenTheEvaluationFails() {
        doThrow(new FraudDetectionException(EErrorMessage.MODEL_EVALUATION_FAILED.message(), new IllegalStateException()))
            .when(this.modelEvaluationRecorder).evaluateAndSave();

        this.modelTrainingService.startTraining();
        runScheduledTask();

        assertThat(this.modelTrainingService.getTrainingStatus()).isEqualTo(ETrainingStatus.READY);
    }

    @Test
    void rejectsASecondTrainingWhileOneIsRunning() {
        this.modelTrainingService.startTraining();

        assertThatThrownBy(this.modelTrainingService::startTraining)
            .isInstanceOf(TrainingInProgressException.class);
        assertThat(this.scheduledTasks).hasSize(1);
    }

    @Test
    void allowsANewTrainingAfterAFailure() {
        doThrow(new FraudDetectionException(EErrorMessage.MODEL_TRAINING_FAILED.message(), new IllegalStateException()))
            .doNothing()
            .when(this.fraudDetector).train();

        this.modelTrainingService.startTraining();
        runScheduledTask();
        assertThat(this.modelTrainingService.getTrainingStatus()).isEqualTo(ETrainingStatus.FAILED);
        verifyNoInteractions(this.modelEvaluationRecorder);

        this.modelTrainingService.startTraining();
        runScheduledTask();
        assertThat(this.modelTrainingService.getTrainingStatus()).isEqualTo(ETrainingStatus.READY);
    }

    @Test
    void doesNotStayInTrainingWhenTheTaskIsRejected() {
        ModelTrainingService rejecting = new ModelTrainingService(this.fraudDetector, this.modelEvaluationRecorder,
            task -> {
                throw new RejectedExecutionException("Queue is full!");
            });

        assertThatThrownBy(rejecting::startTraining).isInstanceOf(RejectedExecutionException.class);
        assertThat(rejecting.getTrainingStatus()).isEqualTo(ETrainingStatus.FAILED);
    }

    private void runScheduledTask() {
        this.scheduledTasks.removeFirst().run();
    }
}
