package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IFraudDetector;
import com.ai.ml.weka.fraud.application.port.in.IModelEvaluationRecorder;
import com.ai.ml.weka.fraud.application.port.in.IModelTrainer;
import com.ai.ml.weka.fraud.application.port.in.IModelTrainingStatusQuery;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ModelTrainingService implements IModelTrainer, IModelTrainingStatusQuery {
    private static final Logger log = LoggerFactory.getLogger(ModelTrainingService.class);
    private final IFraudDetector fraudDetector;
    private final IModelEvaluationRecorder modelEvaluationRecorder;
    private final Executor executor;
    private final AtomicReference<ETrainingStatus> trainingStatusAtomicReference =
        new AtomicReference<>(ETrainingStatus.NOT_TRAINED);

    public ModelTrainingService(IFraudDetector fraudDetector,
                                IModelEvaluationRecorder modelEvaluationRecorder,
                                Executor executor) {
        this.fraudDetector = fraudDetector;
        this.modelEvaluationRecorder = modelEvaluationRecorder;
        this.executor = executor;
    }

    @Override
    public void startTraining() {
        if (this.trainingStatusAtomicReference.getAndSet(ETrainingStatus.TRAINING) == ETrainingStatus.TRAINING) {
            throw new TrainingInProgressException();
        }

        try {
            this.executor.execute(this::train);
        } catch (RejectedExecutionException ex) {
            this.trainingStatusAtomicReference.set(ETrainingStatus.FAILED);
            throw ex;
        }
    }

    @Override
    public ETrainingStatus getTrainingStatus() {
        return this.trainingStatusAtomicReference.get();
    }

    private void train() {
        ETrainingStatus trainingStatusResult = ETrainingStatus.FAILED;

        try {
            log.info("Training fraud detection model...");
            this.fraudDetector.train();
            evaluateModel();
            trainingStatusResult = ETrainingStatus.READY;
            log.info("Fraud detection model is ready!");
        } catch (RuntimeException ex) {
            log.error("Fraud detection model training failed!", ex);
        } finally {
            this.trainingStatusAtomicReference.set(trainingStatusResult);
        }
    }

    private void evaluateModel() {
        try {
            this.modelEvaluationRecorder.evaluateAndSave();
        } catch (RuntimeException ex) {
            log.error("The model evaluation could not be saved!", ex);
        }
    }
}
