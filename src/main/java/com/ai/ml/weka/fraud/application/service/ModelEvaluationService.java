package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.application.port.out.IModelEvaluator;
import com.ai.ml.weka.fraud.application.port.in.IModelEvaluationQuery;
import com.ai.ml.weka.fraud.application.port.in.IModelEvaluationRecorder;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class ModelEvaluationService implements IModelEvaluationQuery, IModelEvaluationRecorder {
    private final IModelEvaluator modelEvaluator;
    private final IModelEvaluationRepository modelEvaluationRepository;
    private final Clock clock;

    public ModelEvaluationService(IModelEvaluator modelEvaluator,
                                  IModelEvaluationRepository modelEvaluationRepository,
                                  Clock clock) {
        this.modelEvaluator = modelEvaluator;
        this.modelEvaluationRepository = modelEvaluationRepository;
        this.clock = clock;
    }

    @Override
    public ModelEvaluationSnapshot evaluateAndSave() {
        ModelEvaluationSnapshot snapshot =
            new ModelEvaluationSnapshot(this.clock.instant(), this.modelEvaluator.evaluate());
        return this.modelEvaluationRepository.save(snapshot);
    }

    @Override
    public ModelEvaluationSnapshot findLatest() {
        return this.modelEvaluationRepository.findLatest()
            .orElseThrow(ModelEvaluationNotFoundException::new);
    }

    @Override
    public ModelEvaluationSnapshot findById(long id) {
        return this.modelEvaluationRepository.findById(id)
            .orElseThrow(() -> new ModelEvaluationNotFoundException(id));
    }

    @Override
    public PagedResult<ModelEvaluationSnapshot> findAll(PageWindow pageWindow) {
        return this.modelEvaluationRepository.findAll(pageWindow);
    }
}
