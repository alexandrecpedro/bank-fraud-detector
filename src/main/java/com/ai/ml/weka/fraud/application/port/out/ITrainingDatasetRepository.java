package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;

import java.util.Optional;

public interface ITrainingDatasetRepository {
    Optional<TrainingDataset> findByChecksum(String checksum);

    TrainingDataset save(TrainingDataset dataset);
}
