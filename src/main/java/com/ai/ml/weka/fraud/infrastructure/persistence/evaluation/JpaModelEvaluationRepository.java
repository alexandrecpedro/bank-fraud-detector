package com.ai.ml.weka.fraud.infrastructure.persistence.evaluation;

import com.ai.ml.weka.fraud.application.port.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaModelEvaluationRepository implements IModelEvaluationRepository {
    private final ISpringDataModelEvaluationRepository springDataModelEvaluationRepository;

    public JpaModelEvaluationRepository(ISpringDataModelEvaluationRepository springDataModelEvaluationRepository) {
        this.springDataModelEvaluationRepository = springDataModelEvaluationRepository;
    }

    @Override
    public ModelEvaluationSnapshot save(ModelEvaluationSnapshot snapshot) {
        return this.springDataModelEvaluationRepository.save(ModelEvaluationEntity.fromDomain(snapshot))
            .toDomain();
    }

    @Override
    public Optional<ModelEvaluationSnapshot> findLatest() {
        return this.springDataModelEvaluationRepository.findFirstByOrderByEvaluatedAtDescIdDesc()
            .map(ModelEvaluationEntity::toDomain);
    }
}
