package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.application.port.IFraudDetector;
import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class FraudAnalysisService {
    private static final Logger log = LoggerFactory.getLogger(FraudAnalysisService.class);
    private final IFraudDetector fraudDetector;
    private final MeterRegistry meterRegistry;
    private final Timer inferenceTimer;
    private final IFraudAnalysisRepository analysisRepository;

    public FraudAnalysisService(IFraudDetector fraudDetector,
                                MeterRegistry meterRegistry,
                                IFraudAnalysisRepository analysisRepository) {
        this.analysisRepository = analysisRepository;
        this.fraudDetector = fraudDetector;
        this.meterRegistry = meterRegistry;
        this.inferenceTimer = meterRegistry.timer("fraud.inference");
    }

    public boolean analyze(Transaction transaction) {
        log.debug("Starting inference: origin={}", transaction.origin());
        boolean isFraud = this.inferenceTimer.record(() -> this.fraudDetector.detectFraud(transaction));
        this.meterRegistry.counter("fraud.predictions", "fraud", String.valueOf(isFraud)).increment();
        this.saveToHistory(new FraudAnalysis(transaction, isFraud, Instant.now()));
        log.info("Transaction analyzed: origin={} fraud={}", transaction.origin(), isFraud);
        return isFraud;
    }

    private void saveToHistory(FraudAnalysis fraudAnalysis) {
        try {
            this.analysisRepository.save(fraudAnalysis);
        } catch (RuntimeException ex) {
            this.meterRegistry.counter("fraud.analyses.save.failures").increment();
            log.error("Could not save the analysis to the history!", ex);
        }
    }

    public PagedResult<FraudAnalysis> findAnalyses(FraudAnalysisFilter fraudAnalysisFilter, PageQuery pageQuery) {
        return this.analysisRepository.find(fraudAnalysisFilter, pageQuery);
    }

    public FraudAnalysis findAnalysisById(long id) {
        return this.analysisRepository.findById(id)
            .orElseThrow(() -> new AnalysisNotFoundException(id));
    }
}
