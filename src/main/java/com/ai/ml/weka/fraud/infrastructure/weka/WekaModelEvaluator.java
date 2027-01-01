package com.ai.ml.weka.fraud.infrastructure.weka;

import com.ai.ml.weka.fraud.application.port.out.IModelEvaluator;
import com.ai.ml.weka.fraud.application.port.out.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.classifiers.rules.ZeroR;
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

            Evaluation evaluation = crossValidate(this.classifier, dataset, folds);
            // ZeroR always answers the most frequent class: the minimum the model has to beat
            Evaluation baseline = crossValidate(new ZeroR(), dataset, folds);

            // Area under the precision-recall curve: more informative than accuracy when fraud is rare
            double prAuc = evaluation.areaUnderPRC(fraudClass);
            double baselinePrAuc = baseline.areaUnderPRC(fraudClass);

            log.info("Model evaluated: folds={} accuracy={}% baselineAccuracy={}% prAuc={} baselinePrAuc={}",
                folds, evaluation.pctCorrect(), baseline.pctCorrect(), prAuc, baselinePrAuc);

            return new ModelEvaluation(
                dataset.numInstances(),
                folds,
                finiteOrNull(evaluation.pctCorrect() / 100),
                finiteOrNull(baseline.pctCorrect() / 100),
                finiteOrNull(evaluation.precision(fraudClass)),
                finiteOrNull(evaluation.recall(fraudClass)),
                finiteOrNull(evaluation.fMeasure(fraudClass)),
                finiteOrNull(prAuc),
                finiteOrNull(baselinePrAuc),
                (int) evaluation.numTruePositives(fraudClass),
                (int) evaluation.numFalsePositives(fraudClass),
                (int) evaluation.numTrueNegatives(fraudClass),
                (int) evaluation.numFalseNegatives(fraudClass));
        } catch (Exception ex) {
            throw new FraudDetectionException(EErrorMessage.MODEL_EVALUATION_FAILED.message(), ex);
        }
    }

    // Weka trains a copy of the classifier on each fold
    private static Evaluation crossValidate(Classifier classifier, Instances dataset, int folds) throws Exception {
        Evaluation evaluation = new Evaluation(dataset);
        evaluation.crossValidateModel(classifier, dataset, folds, new Random(RANDOM_SEED));
        return evaluation;
    }

    private static Double finiteOrNull(double value) {
        return Double.isFinite(value) ? value : null;
    }
}
