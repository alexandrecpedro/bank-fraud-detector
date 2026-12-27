package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;

public interface IModelEvaluator {
    ModelEvaluation evaluate();
}
