package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;

public interface IModelEvaluationRecorder {
    ModelEvaluationSnapshot evaluateAndSave();
}
