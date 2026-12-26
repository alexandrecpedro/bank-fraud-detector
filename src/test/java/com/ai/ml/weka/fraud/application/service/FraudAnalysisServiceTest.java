package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.IFraudDetector;
import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.ai.ml.weka.fraud.application.port.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static com.ai.ml.weka.fraud.domain.model.EOrigin.INTERNATIONAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class FraudAnalysisServiceTest {
    private static final FraudAnalysis ANALYSIS = new FraudAnalysis(
        1L, new Transaction(5000, INTERNATIONAL), true, Instant.parse("2026-01-01T10:00:00Z"));

    private final IFraudDetector fraudDetector = mock(IFraudDetector.class);
    private final SimpleMeterRegistry simpleMeterRegistry = new SimpleMeterRegistry();
    private final IFraudAnalysisRepository analysisRepository = mock(IFraudAnalysisRepository.class);
    private final FraudAnalysisService fraudAnalysisService = new FraudAnalysisService(fraudDetector, simpleMeterRegistry, analysisRepository);

    @Test
    void returnsDetectorResultAndRecordsMetrics() {
        Transaction transaction = new Transaction(5000, INTERNATIONAL);
        when(this.fraudDetector.detectFraud(transaction)).thenReturn(true);
        boolean isFraud = this.fraudAnalysisService.analyze(transaction);
        assertThat(isFraud).isTrue();
        verify(this.analysisRepository).save(any(FraudAnalysis.class));
        assertThat(this.simpleMeterRegistry.timer("fraud.inference").count()).isEqualTo(1);
        assertThat(this.simpleMeterRegistry.counter("fraud.predictions", "fraud", "true").count()).isEqualTo(1);
    }

    @Test
    void returnsTheResultEvenWhenTheHistoryCannotBeSaved() {
        Transaction transaction = new Transaction(5000, INTERNATIONAL);
        when(this.fraudDetector.detectFraud(transaction)).thenReturn(true);
        doThrow(new IllegalStateException("Database is down!"))
            .when(this.analysisRepository).save(any(FraudAnalysis.class));

        boolean isFraud = this.fraudAnalysisService.analyze(transaction);

        assertThat(isFraud).isTrue();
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
            .hasMessage("Analysis not found: 99");
    }
}
