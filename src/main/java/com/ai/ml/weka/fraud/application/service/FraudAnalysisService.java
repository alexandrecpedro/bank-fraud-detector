package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.application.port.out.IFraudDetector;
import com.ai.ml.weka.fraud.application.port.in.IFraudAnalysisQuery;
import com.ai.ml.weka.fraud.application.port.in.IFraudAnalyzer;
import com.ai.ml.weka.fraud.domain.exception.AnalysisNotFoundException;
import com.ai.ml.weka.fraud.domain.model.analysis.*;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.rule.IFraudRule;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class FraudAnalysisService implements IFraudAnalyzer, IFraudAnalysisQuery {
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
    private final FraudThreshold fraudThreshold;
    private final Clock clock;

    public FraudAnalysisService(IFraudDetector fraudDetector,
                                MeterRegistry meterRegistry,
                                IFraudAnalysisRepository analysisRepository,
                                List<IFraudRule> fraudRules,
                                FraudThreshold fraudThreshold,
                                Clock clock) {
        this.analysisRepository = analysisRepository;
        this.fraudDetector = fraudDetector;
        this.meterRegistry = meterRegistry;
        this.inferenceTimer = meterRegistry.timer(INFERENCE_TIMER);
        this.fraudRules = List.copyOf(fraudRules);
        this.fraudThreshold = fraudThreshold;
        this.clock = clock;
    }

    @Override
    public FraudVerdict analyze(Transaction transaction) {
        log.debug("Starting inference: origin={}", transaction.origin());
        double probability = this.inferenceTimer.record(() -> this.fraudDetector.fraudProbability(transaction));
        FraudVerdict fraudVerdict = this.judge(transaction, probability);
        this.meterRegistry.counter(PREDICTIONS_COUNTER, FRAUD_TAG, String.valueOf(fraudVerdict.isFraud())).increment();
        this.saveToHistory(FraudAnalysis.of(transaction, fraudVerdict, this.clock.instant()));
        log.info("Transaction analyzed: origin={} fraud={} probability={} reasons={}",
            transaction.origin(), fraudVerdict.isFraud(), probability, fraudVerdict.reasons());
        return fraudVerdict;
    }

    /** Model first, then every rule that matches. */
    private FraudVerdict judge(Transaction transaction, double probability) {
        Stream<EFraudReason> modelReason = Optional.of(EFraudReason.MODEL)
            .filter(reason -> this.fraudThreshold.isReachedBy(probability))
            .stream();
        Stream<EFraudReason> ruleReasons = this.fraudRules.stream()
            .filter(rule -> rule.matches(transaction))
            .map(IFraudRule::reason);
        return new FraudVerdict(Stream.concat(modelReason, ruleReasons).toList(), probability);
    }

    private void saveToHistory(FraudAnalysis fraudAnalysis) {
        try {
            this.analysisRepository.save(fraudAnalysis);
        } catch (RuntimeException ex) {
            this.meterRegistry.counter(SAVE_FAILURES_COUNTER).increment();
            log.error("Could not save the analysis to the history!", ex);
        }
    }

    @Override
    public PagedResult<FraudAnalysis> findAnalyses(FraudAnalysisFilter fraudAnalysisFilter, PageQuery pageQuery) {
        return this.analysisRepository.find(fraudAnalysisFilter, pageQuery);
    }

    @Override
    public FraudAnalysis findAnalysisById(long id) {
        return this.analysisRepository.findById(id)
            .orElseThrow(() -> new AnalysisNotFoundException(id));
    }
}
