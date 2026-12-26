package com.ai.ml.weka.fraud.infrastructure.persistence.training;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ISpringDataTrainingDatasetRepository extends JpaRepository<TrainingDatasetEntity, Long> {
    @EntityGraph(attributePaths = "examples")
    Optional<TrainingDatasetEntity> findByChecksum(String checksum);
}
