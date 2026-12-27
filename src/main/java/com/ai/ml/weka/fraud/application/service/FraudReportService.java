package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.application.port.out.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.application.port.out.IReportGenerator;
import com.ai.ml.weka.fraud.application.port.in.IFraudReportQuery;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.report.FraudReport;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.springframework.stereotype.Service;

import java.time.Clock;

/** Builds the fraud report from what is stored; nothing is recalculated. */
@Service
public class FraudReportService implements IFraudReportQuery {
    static final int RECENT_ANALYSES_LIMIT = 50;

    private static final FraudAnalysisFilter ALL_ANALYSES =
        new FraudAnalysisFilter(null, null, null, null, null, null);
    private static final FraudAnalysisFilter FRAUDS_ONLY =
        new FraudAnalysisFilter(null, true, null, null, null, null);
    private static final PageQuery MOST_RECENT =
        new PageQuery(1, RECENT_ANALYSES_LIMIT, EAnalysisSortField.ANALYZED_AT, false);
    /** Only the total of the result is used. */
    private static final PageQuery COUNT_ONLY =
        new PageQuery(1, 1, EAnalysisSortField.ANALYZED_AT, false);

    private final IModelEvaluationRepository modelEvaluationRepository;
    private final IFraudAnalysisRepository fraudAnalysisRepository;
    private final IReportGenerator reportGenerator;
    private final Clock clock;

    public FraudReportService(IModelEvaluationRepository modelEvaluationRepository,
                              IFraudAnalysisRepository fraudAnalysisRepository,
                              IReportGenerator reportGenerator,
                              Clock clock) {
        this.modelEvaluationRepository = modelEvaluationRepository;
        this.fraudAnalysisRepository = fraudAnalysisRepository;
        this.reportGenerator = reportGenerator;
        this.clock = clock;
    }

    @Override
    public byte[] generateReport() {
        return this.reportGenerator.generateReport(this.buildReport());
    }

    private FraudReport buildReport() {
        ModelEvaluationSnapshot modelEvaluationSnapshot = this.modelEvaluationRepository.findLatest()
            .orElseThrow(ModelEvaluationNotFoundException::new);
        // Frauds are counted first: analyses are only added, so the later total is never smaller.
        long totalFrauds = this.fraudAnalysisRepository.find(FRAUDS_ONLY, COUNT_ONLY).totalElements();
        PagedResult<FraudAnalysis> recent = this.fraudAnalysisRepository.find(ALL_ANALYSES, MOST_RECENT);

        return new FraudReport(
            this.clock.instant(),
            modelEvaluationSnapshot,
            recent.totalElements(),
            totalFrauds,
            recent.content());
    }
}
