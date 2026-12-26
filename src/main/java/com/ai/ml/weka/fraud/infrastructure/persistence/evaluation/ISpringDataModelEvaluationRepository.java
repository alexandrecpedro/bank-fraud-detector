package com.ai.ml.weka.fraud.infrastructure.persistence.evaluation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ISpringDataModelEvaluationRepository extends JpaRepository<ModelEvaluationEntity, Long> {
    Optional<ModelEvaluationEntity> findFirstByOrderByEvaluatedAtDescIdDesc();
}
