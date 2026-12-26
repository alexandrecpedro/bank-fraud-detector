package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.application.port.IModelEvaluator;
import com.ai.ml.weka.fraud.domain.exception.ModelEvaluationNotFoundException;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ModelEvaluationService {
    private final IModelEvaluator modelEvaluator;
    private final IModelEvaluationRepository modelEvaluationRepository;

    public ModelEvaluationService(IModelEvaluator modelEvaluator,
                                  IModelEvaluationRepository modelEvaluationRepository) {
        this.modelEvaluator = modelEvaluator;
        this.modelEvaluationRepository = modelEvaluationRepository;
    }

    public ModelEvaluationSnapshot evaluateAndSave() {
        ModelEvaluationSnapshot snapshot =
            new ModelEvaluationSnapshot(Instant.now(), this.modelEvaluator.evaluate());
        return this.modelEvaluationRepository.save(snapshot);
    }

    public ModelEvaluationSnapshot findLatest() {
        return this.modelEvaluationRepository.findLatest()
            .orElseThrow(ModelEvaluationNotFoundException::new);
    }
}
