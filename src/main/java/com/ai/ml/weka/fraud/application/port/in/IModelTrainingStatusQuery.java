package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;

/** Reads the state of the latest training attempt. */
public interface IModelTrainingStatusQuery {
    ETrainingStatus getTrainingStatus();
}
