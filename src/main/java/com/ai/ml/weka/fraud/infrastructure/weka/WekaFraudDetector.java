package com.ai.ml.weka.fraud.infrastructure.weka;

import com.ai.ml.weka.fraud.application.port.out.IFraudDetector;
import com.ai.ml.weka.fraud.application.port.out.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.ModelNotReadyException;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import org.springframework.stereotype.Component;
import weka.classifiers.AbstractClassifier;
import weka.classifiers.Classifier;

import java.util.Optional;

@Component
public class WekaFraudDetector implements IFraudDetector {
    private final Classifier classifierTemplate;
    private final ITrainingDataProvider trainingDataProvider;
    private final WekaTransactionMapper wekaTransactionMapper;
    private volatile Classifier classifierModel;

    public WekaFraudDetector(Classifier classifier,
                             ITrainingDataProvider trainingDataProvider,
                             WekaTransactionMapper wekaTransactionMapper) {
        this.classifierTemplate = classifier;
        this.trainingDataProvider = trainingDataProvider;
        this.wekaTransactionMapper = wekaTransactionMapper;
    }

    @Override
    public void train() {
        try {
            Classifier candidateClassifier = AbstractClassifier.makeCopy(classifierTemplate);
            candidateClassifier.buildClassifier(
                    this.wekaTransactionMapper.toDataset(
                            this.trainingDataProvider.getExamples()
                    )
            );
            this.classifierModel = candidateClassifier;
        } catch (Exception ex) {
            throw new FraudDetectionException("The model could not be trained!", ex);
        }
    }

    @Override
    public boolean isReady() {
        return this.classifierModel != null;
    }

    @Override
    public double fraudProbability(Transaction transaction) {
        Classifier currentClassifier = this.currentClassifier();

        try {
            double[] distribution = currentClassifier.distributionForInstance(
                this.wekaTransactionMapper.toInstance(transaction)
            );

            return distribution[this.wekaTransactionMapper.fraudClassIndex()];
        } catch (Exception ex) {
            throw new FraudDetectionException("The transaction could not be classified!", ex);
        }
    }

    private Classifier currentClassifier() {
        return Optional.ofNullable(this.classifierModel)
            .orElseThrow(() -> new ModelNotReadyException("The model should be trained before detecting fraud!"));
    }
}
