package com.ai.ml.weka.fraud.application.port;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;

import java.util.Optional;

public interface IModelEvaluationRepository {
    ModelEvaluationSnapshot save(ModelEvaluationSnapshot snapshot);

    Optional<ModelEvaluationSnapshot> findLatest();
}
