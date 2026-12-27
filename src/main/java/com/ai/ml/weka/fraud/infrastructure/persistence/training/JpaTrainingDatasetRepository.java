package com.ai.ml.weka.fraud.infrastructure.persistence.training;

import com.ai.ml.weka.fraud.application.port.out.ITrainingDatasetRepository;
import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaTrainingDatasetRepository implements ITrainingDatasetRepository {
    private final ISpringDataTrainingDatasetRepository springDataRepository;

    public JpaTrainingDatasetRepository(ISpringDataTrainingDatasetRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<TrainingDataset> findByChecksum(String checksum) {
        return this.springDataRepository.findByChecksum(checksum)
            .map(TrainingDatasetEntity::toDomain);
    }

    @Override
    public TrainingDataset save(TrainingDataset dataset) {
        return this.springDataRepository.save(TrainingDatasetEntity.fromDomain(dataset))
            .toDomain();
    }
}
