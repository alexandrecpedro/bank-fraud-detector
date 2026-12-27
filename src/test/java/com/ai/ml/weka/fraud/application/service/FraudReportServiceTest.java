package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.application.port.out.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.application.port.out.IReportGenerator;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.report.FraudReport;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FraudReportServiceTest {
    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final FraudAnalysisFilter ALL_ANALYSES =
        new FraudAnalysisFilter(null, null, null, null, null, null);
    private static final FraudAnalysisFilter FRAUDS_ONLY =
        new FraudAnalysisFilter(null, true, null, null, null, null);
    private static final PageQuery MOST_RECENT = new PageQuery(
        1, FraudReportService.RECENT_ANALYSES_LIMIT, EAnalysisSortField.ANALYZED_AT, false);
    private static final PageQuery COUNT_ONLY =
        new PageQuery(1, 1, EAnalysisSortField.ANALYZED_AT, false);

    @Mock
    private IModelEvaluationRepository modelEvaluationRepository;
    @Mock
    private IFraudAnalysisRepository fraudAnalysisRepository;
    @Mock
    private IReportGenerator reportGenerator;

    private FraudReportService fraudReportService;

    @BeforeEach
    void setUp() {
        this.fraudReportService = new FraudReportService(this.modelEvaluationRepository, this.fraudAnalysisRepository,
            this.reportGenerator, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "10, 0", "120, 7", "3, 3"})
    void buildsTheReportFromTheStoredData(long totalAnalyses, long totalFrauds) {
        ModelEvaluationSnapshot evaluation = mock(ModelEvaluationSnapshot.class);
        List<FraudAnalysis> recent = List.of(mock(FraudAnalysis.class));
        byte[] document = {1, 2, 3};
        when(this.modelEvaluationRepository.findLatest()).thenReturn(Optional.of(evaluation));
        when(this.fraudAnalysisRepository.find(FRAUDS_ONLY, COUNT_ONLY)).thenReturn(page(List.of(), totalFrauds));
        when(this.fraudAnalysisRepository.find(ALL_ANALYSES, MOST_RECENT)).thenReturn(page(recent, totalAnalyses));
        ArgumentCaptor<FraudReport> report = ArgumentCaptor.forClass(FraudReport.class);
        when(this.reportGenerator.generateReport(report.capture())).thenReturn(document);

        assertThat(this.fraudReportService.generateReport()).isEqualTo(document);
        assertThat(report.getValue())
            .isEqualTo(new FraudReport(NOW, evaluation, totalAnalyses, totalFrauds, recent));
    }

    @Test
    void countsTheFraudsBeforeTheTotal() {
        when(this.modelEvaluationRepository.findLatest())
            .thenReturn(Optional.of(mock(ModelEvaluationSnapshot.class)));
        when(this.fraudAnalysisRepository.find(FRAUDS_ONLY, COUNT_ONLY)).thenReturn(page(List.of(), 0));
        when(this.fraudAnalysisRepository.find(ALL_ANALYSES, MOST_RECENT)).thenReturn(page(List.of(), 0));

        this.fraudReportService.generateReport();

        InOrder order = inOrder(this.fraudAnalysisRepository);
        order.verify(this.fraudAnalysisRepository).find(FRAUDS_ONLY, COUNT_ONLY);
        order.verify(this.fraudAnalysisRepository).find(ALL_ANALYSES, MOST_RECENT);
    }

    @Test
    void failsWhenThereIsNoStoredEvaluation() {
        when(this.modelEvaluationRepository.findLatest()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> this.fraudReportService.generateReport())
            .isInstanceOf(ModelEvaluationNotFoundException.class);
        verifyNoInteractions(this.fraudAnalysisRepository, this.reportGenerator);
    }

    private static PagedResult<FraudAnalysis> page(List<FraudAnalysis> content, long total) {
        return new PagedResult<>(content, 1, 1, total);
    }
}
