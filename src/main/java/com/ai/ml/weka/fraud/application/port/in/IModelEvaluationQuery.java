package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;

public interface IModelEvaluationQuery {
    ModelEvaluationSnapshot findLatest();

    ModelEvaluationSnapshot findById(long id);

    PagedResult<ModelEvaluationSnapshot> findAll(PageWindow pageWindow);
}
