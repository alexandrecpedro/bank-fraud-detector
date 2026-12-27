package com.ai.ml.weka.fraud.application.port.in;

/** Starts a model training in background. */
public interface IModelTrainer {

    /**
     * @throws com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException
     *     if a training is already running
     */
    void startTraining();
}
