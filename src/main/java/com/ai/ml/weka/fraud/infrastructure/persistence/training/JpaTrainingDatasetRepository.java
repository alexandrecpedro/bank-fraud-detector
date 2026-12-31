package com.ai.ml.weka.fraud.infrastructure.persistence.training;

import com.ai.ml.weka.fraud.application.port.out.ITrainingDatasetRepository;
import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaTrainingDatasetRepository implements ITrainingDatasetRepository {
    private final ITrainingDatasetEntityRepository trainingDatasetEntityRepository;

    public JpaTrainingDatasetRepository(ITrainingDatasetEntityRepository trainingDatasetEntityRepository) {
        this.trainingDatasetEntityRepository = trainingDatasetEntityRepository;
    }

    @Override
    public Optional<TrainingDataset> findByChecksum(String checksum) {
        return this.trainingDatasetEntityRepository.findByChecksum(checksum)
            .map(TrainingDatasetEntity::toDomain);
    }

    @Override
    public TrainingDataset save(TrainingDataset dataset) {
        return this.trainingDatasetEntityRepository.save(TrainingDatasetEntity.fromDomain(dataset))
            .toDomain();
    }
}
