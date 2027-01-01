package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.application.port.out.IModelEvaluator;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class ModelEvaluationServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final long ID = 7L;
    private static final ModelEvaluation EVALUATION =
        new ModelEvaluation(20, 10, 0.9, 0.6, 0.8, 0.9, 0.85, 0.88, 0.45, 7, 1, 11, 1);
    private static final ModelEvaluationSnapshot SNAPSHOT =
        new ModelEvaluationSnapshot(ID, NOW, EVALUATION);

    private final IModelEvaluator modelEvaluator = mock(IModelEvaluator.class);
    private final IModelEvaluationRepository modelEvaluationRepository = mock(IModelEvaluationRepository.class);
    private final ModelEvaluationService modelEvaluationService = new ModelEvaluationService(
        this.modelEvaluator, this.modelEvaluationRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void savesTheEvaluationWithTheCurrentInstant() {
        when(this.modelEvaluator.evaluate()).thenReturn(EVALUATION);
        when(this.modelEvaluationRepository.save(any()))
            .thenAnswer(invocation -> invocation.getArgument(0));

        ModelEvaluationSnapshot snapshot = this.modelEvaluationService.evaluateAndSave();

        assertThat(snapshot).isEqualTo(new ModelEvaluationSnapshot(NOW, EVALUATION));
        verify(this.modelEvaluationRepository).save(snapshot);
    }

    @Test
    void savesNothingWhenTheEvaluationFails() {
        FraudDetectionException failure =
            new FraudDetectionException(EErrorMessage.MODEL_EVALUATION_FAILED.message(), new IllegalStateException());
        when(this.modelEvaluator.evaluate()).thenThrow(failure);

        assertThatThrownBy(this.modelEvaluationService::evaluateAndSave).isSameAs(failure);
        verifyNoInteractions(this.modelEvaluationRepository);
    }

    @Test
    void findsTheLatestSavedEvaluation() {
        when(this.modelEvaluationRepository.findLatest()).thenReturn(Optional.of(SNAPSHOT));

        assertThat(this.modelEvaluationService.findLatest()).isSameAs(SNAPSHOT);
        verifyNoInteractions(this.modelEvaluator);
    }

    @Test
    void failsWhenNoEvaluationWasSaved() {
        when(this.modelEvaluationRepository.findLatest()).thenReturn(Optional.empty());

        assertThatThrownBy(this.modelEvaluationService::findLatest)
            .isInstanceOf(ModelEvaluationNotFoundException.class)
            .hasMessage(EErrorMessage.NO_MODEL_EVALUATION.message());
        verifyNoInteractions(this.modelEvaluator);
    }

    @Test
    void findsASavedEvaluationById() {
        when(this.modelEvaluationRepository.findById(ID)).thenReturn(Optional.of(SNAPSHOT));

        assertThat(this.modelEvaluationService.findById(ID)).isSameAs(SNAPSHOT);
        verifyNoInteractions(this.modelEvaluator);
    }

    @Test
    void failsWhenTheIdDoesNotExist() {
        when(this.modelEvaluationRepository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.modelEvaluationService.findById(ID))
            .isInstanceOf(ModelEvaluationNotFoundException.class)
            .hasMessage(EErrorMessage.MODEL_EVALUATION_NOT_FOUND.message(ID));
        verifyNoInteractions(this.modelEvaluator);
    }

    @Test
    void findsAPageOfSavedEvaluations() {
        PageWindow pageWindow = new PageWindow(1, 20);
        PagedResult<ModelEvaluationSnapshot> page = new PagedResult<>(List.of(SNAPSHOT), 1, 20, 1);
        when(this.modelEvaluationRepository.findAll(pageWindow)).thenReturn(page);

        assertThat(this.modelEvaluationService.findAll(pageWindow)).isSameAs(page);
        verifyNoInteractions(this.modelEvaluator);
    }
}
