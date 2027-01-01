package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.application.port.out.IFraudDetector;
import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.ModelNotReadyException;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.*;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.rule.IFraudRule;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static com.ai.ml.weka.fraud.domain.model.EOrigin.INTERNATIONAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class FraudAnalysisServiceTest {
    private static final FraudAnalysis ANALYSIS = new FraudAnalysis(
        1L, new Transaction(5000, INTERNATIONAL), true, Instant.parse("2026-01-01T10:00:00Z"));
    private static final FraudThreshold THRESHOLD = new FraudThreshold(0.5);
    private static final double FRAUD_PROBABILITY = 0.9;
    private static final double LEGITIMATE_PROBABILITY = 0.1;
    private static final double JUST_BELOW_THRESHOLD = 0.49;
    private static final Instant NOW = Instant.parse("2026-01-02T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final IFraudDetector fraudDetector = mock(IFraudDetector.class);
    private final SimpleMeterRegistry simpleMeterRegistry = new SimpleMeterRegistry();
    private final IFraudAnalysisRepository analysisRepository = mock(IFraudAnalysisRepository.class);
    private final IFraudRule fraudRule = mock(IFraudRule.class);
    private final FraudAnalysisService fraudAnalysisService = new FraudAnalysisService(
        this.fraudDetector, this.simpleMeterRegistry, this.analysisRepository, List.of(this.fraudRule), THRESHOLD, CLOCK);

    @Test
    void returnsDetectorResultAndRecordsMetrics() {
        Transaction transaction = new Transaction(5000, INTERNATIONAL);
        when(this.fraudDetector.fraudProbability(transaction)).thenReturn(FRAUD_PROBABILITY);

        FraudVerdict verdict = this.fraudAnalysisService.analyze(transaction);

        assertThat(verdict.isFraud()).isTrue();
        assertThat(verdict.reasons()).containsExactly(EFraudReason.MODEL);
        assertThat(verdict.fraudProbability()).isEqualTo(FRAUD_PROBABILITY);
        verify(this.analysisRepository).save(any(FraudAnalysis.class));
        assertThat(this.simpleMeterRegistry.timer("fraud.inference").count()).isEqualTo(1);
        assertThat(this.simpleMeterRegistry.counter("fraud.predictions", "fraud", "true").count()).isEqualTo(1);
    }

    @Test
    void returnsTheResultEvenWhenTheHistoryCannotBeSaved() {
        Transaction transaction = new Transaction(5000, INTERNATIONAL);
        when(this.fraudDetector.fraudProbability(transaction)).thenReturn(FRAUD_PROBABILITY);
        doThrow(new IllegalStateException("Database is down!"))
            .when(this.analysisRepository).save(any(FraudAnalysis.class));

        FraudVerdict verdict = this.fraudAnalysisService.analyze(transaction);

        assertThat(verdict.isFraud()).isTrue();
        assertThat(this.simpleMeterRegistry.counter("fraud.analyses.save.failures").count()).isEqualTo(1);
    }

    @Test
    void findsAnalysesWithTheGivenFilterAndPage() {
        FraudAnalysisFilter filter = new FraudAnalysisFilter(INTERNATIONAL, true, null, null, null, null);
        PageQuery pageQuery = new PageQuery(1, 20, EAnalysisSortField.ANALYZED_AT, false);
        PagedResult<FraudAnalysis> expected = new PagedResult<>(List.of(ANALYSIS), 1, 20, 1);
        when(this.analysisRepository.find(filter, pageQuery)).thenReturn(expected);

        assertThat(this.fraudAnalysisService.findAnalyses(filter, pageQuery)).isEqualTo(expected);
    }

    @Test
    void findsAnalysisById() {
        when(this.analysisRepository.findById(1L)).thenReturn(Optional.of(ANALYSIS));

        assertThat(this.fraudAnalysisService.findAnalysisById(1L)).isEqualTo(ANALYSIS);
    }

    @Test
    void failsWhenAnalysisDoesNotExist() {
        when(this.analysisRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.fraudAnalysisService.findAnalysisById(99L))
            .isInstanceOf(AnalysisNotFoundException.class)
            .hasMessage(EErrorMessage.ANALYSIS_NOT_FOUND.message(99L));
    }

    static Stream<Arguments> probabilitiesAndRuleResults() {
        return Stream.of(
            Arguments.of(LEGITIMATE_PROBABILITY, false, List.of()),
            Arguments.of(JUST_BELOW_THRESHOLD, false, List.of()),
            Arguments.of(THRESHOLD.value(), false, List.of(EFraudReason.MODEL)),
            Arguments.of(FRAUD_PROBABILITY, false, List.of(EFraudReason.MODEL)),
            Arguments.of(LEGITIMATE_PROBABILITY, true, List.of(EFraudReason.AMOUNT_ABOVE_LIMIT)),
            Arguments.of(FRAUD_PROBABILITY, true, List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT))
        );
    }

    @ParameterizedTest
    @MethodSource("probabilitiesAndRuleResults")
    void explainsWhyTheTransactionIsFraud(double probability, boolean ruleResult, List<EFraudReason> expectedReasons) {
        Transaction transaction = new Transaction(5000, INTERNATIONAL);
        when(this.fraudDetector.fraudProbability(transaction)).thenReturn(probability);
        when(this.fraudRule.matches(transaction)).thenReturn(ruleResult);
        when(this.fraudRule.reason()).thenReturn(EFraudReason.AMOUNT_ABOVE_LIMIT);

        FraudVerdict verdict = this.fraudAnalysisService.analyze(transaction);

        assertThat(verdict.reasons()).isEqualTo(expectedReasons);
        assertThat(verdict.isFraud()).isEqualTo(!expectedReasons.isEmpty());
        assertThat(verdict.fraudProbability()).isEqualTo(probability);

        verify(this.analysisRepository).save(new FraudAnalysis(
            null, transaction, !expectedReasons.isEmpty(), NOW, probability, expectedReasons));
    }

    @Test
    void doesNotAnswerFromRulesAloneWhileTheModelIsNotReady() {
        Transaction transaction = new Transaction(5000, INTERNATIONAL);
        when(this.fraudDetector.fraudProbability(transaction))
            .thenThrow(new ModelNotReadyException("Model not ready!"));
        when(this.fraudRule.matches(transaction)).thenReturn(true);

        assertThatThrownBy(() -> this.fraudAnalysisService.analyze(transaction))
            .isInstanceOf(ModelNotReadyException.class);
        verifyNoInteractions(this.analysisRepository);
    }
}
