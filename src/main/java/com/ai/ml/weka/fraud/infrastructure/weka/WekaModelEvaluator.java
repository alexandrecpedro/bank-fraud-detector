package com.ai.ml.weka.fraud.infrastructure.weka;

import com.ai.ml.weka.fraud.application.port.IModelEvaluator;
import com.ai.ml.weka.fraud.application.port.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.core.Instances;

import java.util.Random;

@Component
public class WekaModelEvaluator implements IModelEvaluator {

    private static final Logger log = LoggerFactory.getLogger(WekaModelEvaluator.class);
    private static final int MAX_FOLDS = 10;
    private static final long RANDOM_SEED = 42;

    private final Classifier classifier;
    private final ITrainingDataProvider trainingDataProvider;
    private final WekaTransactionMapper wekaTransactionMapper;

    public WekaModelEvaluator(Classifier classifier,
                              ITrainingDataProvider trainingDataProvider,
                              WekaTransactionMapper wekaTransactionMapper) {
        this.classifier = classifier;
        this.trainingDataProvider = trainingDataProvider;
        this.wekaTransactionMapper = wekaTransactionMapper;
    }

    @Override
    public ModelEvaluation evaluate() {
        try {
            Instances dataset = this.wekaTransactionMapper.toDataset(this.trainingDataProvider.getExamples());
            int folds = Math.min(MAX_FOLDS, dataset.numInstances());
            int fraudClass = this.wekaTransactionMapper.fraudClassIndex();

            Evaluation evaluation = new Evaluation(dataset);
            // Weka trains a copy of the classifier on each fold
            evaluation.crossValidateModel(this.classifier, dataset, folds, new Random(RANDOM_SEED));

            log.info("Model evaluated: folds={} accuracy={}%", folds, evaluation.pctCorrect());

            return new ModelEvaluation(
                    dataset.numInstances(),
                    folds,
                    finiteOrNull(evaluation.pctCorrect() / 100),
                    finiteOrNull(evaluation.precision(fraudClass)),
                    finiteOrNull(evaluation.recall(fraudClass)),
                    finiteOrNull(evaluation.fMeasure(fraudClass)),
                    (int) evaluation.numTruePositives(fraudClass),
                    (int) evaluation.numFalsePositives(fraudClass),
                    (int) evaluation.numTrueNegatives(fraudClass),
                    (int) evaluation.numFalseNegatives(fraudClass));
        } catch (Exception ex) {
            throw new FraudDetectionException("The model could not be evaluated!", ex);
        }
    }

    private static Double finiteOrNull(double value) {
        return Double.isFinite(value) ? value : null;
    }
}
