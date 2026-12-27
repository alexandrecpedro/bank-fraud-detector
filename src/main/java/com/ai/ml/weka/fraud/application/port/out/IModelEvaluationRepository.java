package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;

import java.util.Optional;

public interface IModelEvaluationRepository {
    ModelEvaluationSnapshot save(ModelEvaluationSnapshot snapshot);

    Optional<ModelEvaluationSnapshot> findLatest();

    Optional<ModelEvaluationSnapshot> findById(Long id);

    PagedResult<ModelEvaluationSnapshot> findAll(PageWindow pageWindow);
}
