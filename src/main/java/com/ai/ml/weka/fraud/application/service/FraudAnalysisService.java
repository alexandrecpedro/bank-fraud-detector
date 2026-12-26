package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.application.port.IFraudDetector;
import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudVerdict;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.rule.IFraudRule;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class FraudAnalysisService {
    private static final Logger log = LoggerFactory.getLogger(FraudAnalysisService.class);
    private static final String INFERENCE_TIMER = "fraud.inference";
    private static final String PREDICTIONS_COUNTER = "fraud.predictions";
    private static final String FRAUD_TAG = "fraud";
    private static final String SAVE_FAILURES_COUNTER = "fraud.analyses.save.failures";

    private final IFraudDetector fraudDetector;
    private final MeterRegistry meterRegistry;
    private final Timer inferenceTimer;
    private final IFraudAnalysisRepository analysisRepository;
    private final List<IFraudRule> fraudRules;

    public FraudAnalysisService(IFraudDetector fraudDetector,
                                MeterRegistry meterRegistry,
                                IFraudAnalysisRepository analysisRepository,
                                List<IFraudRule> fraudRules) {
        this.analysisRepository = analysisRepository;
        this.fraudDetector = fraudDetector;
        this.meterRegistry = meterRegistry;
        this.inferenceTimer = meterRegistry.timer(INFERENCE_TIMER);
        this.fraudRules = List.copyOf(fraudRules);
    }

    public FraudVerdict analyze(Transaction transaction) {
        log.debug("Starting inference: origin={}", transaction.origin());
        boolean flaggedByModel = this.inferenceTimer.record(() -> this.fraudDetector.detectFraud(transaction));
        FraudVerdict fraudVerdict = this.judge(transaction, flaggedByModel);
        this.meterRegistry.counter(PREDICTIONS_COUNTER, FRAUD_TAG, String.valueOf(fraudVerdict.isFraud())).increment();
        this.saveToHistory(new FraudAnalysis(transaction, fraudVerdict.isFraud(), Instant.now()));
        log.info("Transaction analyzed: origin={} fraud={} reasons={}", transaction.origin(), fraudVerdict.isFraud(), fraudVerdict.reasons());
        return fraudVerdict;
    }

    /** Model first, then every rule that matches. */
    private FraudVerdict judge(Transaction transaction, boolean flaggedByModel) {
        Stream<EFraudReason> modelReason = Optional.of(EFraudReason.MODEL)
            .filter(reason -> flaggedByModel)
            .stream();
        Stream<EFraudReason> ruleReasons = this.fraudRules.stream()
            .filter(rule -> rule.matches(transaction))
            .map(IFraudRule::reason);
        return new FraudVerdict(Stream.concat(modelReason, ruleReasons).toList());
    }

    private void saveToHistory(FraudAnalysis fraudAnalysis) {
        try {
            this.analysisRepository.save(fraudAnalysis);
        } catch (RuntimeException ex) {
            this.meterRegistry.counter(SAVE_FAILURES_COUNTER).increment();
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
