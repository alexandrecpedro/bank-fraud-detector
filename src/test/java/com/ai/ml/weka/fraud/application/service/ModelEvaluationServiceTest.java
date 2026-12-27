package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.application.port.IModelEvaluator;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class ModelEvaluationServiceTest {
    private final IModelEvaluator modelEvaluator = mock(IModelEvaluator.class);
    private final IModelEvaluationRepository modelEvaluationRepository = mock(IModelEvaluationRepository.class);
    private final ModelEvaluationService modelEvaluationService =
        new ModelEvaluationService(this.modelEvaluator, this.modelEvaluationRepository);

    @Test
    void savesTheEvaluationWithTheCurrentInstant() {
        ModelEvaluation evaluation =
            new ModelEvaluation(20, 10, 0.9, 0.6, 0.8, 0.9, 0.85, 7, 1, 11, 1);
        when(this.modelEvaluator.evaluate()).thenReturn(evaluation);
        when(this.modelEvaluationRepository.save(any()))
            .thenAnswer(invocation -> invocation.getArgument(0));
        Instant before = Instant.now();

        ModelEvaluationSnapshot snapshot = this.modelEvaluationService.evaluateAndSave();

        assertThat(snapshot.modelEvaluation()).isEqualTo(evaluation);
        assertThat(snapshot.evaluatedAt()).isBetween(before, Instant.now());
        verify(this.modelEvaluationRepository).save(snapshot);
    }

    @Test
    void savesNothingWhenTheEvaluationFails() {
        FraudDetectionException failure =
            new FraudDetectionException("The model could not be evaluated!", new IllegalStateException());
        when(this.modelEvaluator.evaluate()).thenThrow(failure);

        assertThatThrownBy(this.modelEvaluationService::evaluateAndSave).isSameAs(failure);
        verifyNoInteractions(this.modelEvaluationRepository);
    }

    @Test
    void findsTheLatestSavedEvaluation() {
        ModelEvaluationSnapshot snapshot = new ModelEvaluationSnapshot(
            Instant.now(), new ModelEvaluation(20, 10, 0.9, 0.6, 0.8, 0.9, 0.85, 7, 1, 11, 1));
        when(this.modelEvaluationRepository.findLatest()).thenReturn(Optional.of(snapshot));

        assertThat(this.modelEvaluationService.findLatest()).isSameAs(snapshot);
        verifyNoInteractions(this.modelEvaluator);
    }

    @Test
    void failsWhenNoEvaluationWasSaved() {
        when(this.modelEvaluationRepository.findLatest()).thenReturn(Optional.empty());

        assertThatThrownBy(this.modelEvaluationService::findLatest)
            .isInstanceOf(ModelEvaluationNotFoundException.class);
        verifyNoInteractions(this.modelEvaluator);
    }
}
