package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.ITrainingDataProvider;
import com.ai.ml.weka.fraud.application.port.out.ITrainingDataSource;
import com.ai.ml.weka.fraud.application.port.out.ITrainingDatasetRepository;
import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TrainingDatasetService implements ITrainingDataProvider {
    private static final Logger log = LoggerFactory.getLogger(TrainingDatasetService.class);
    private final ITrainingDataSource trainingDataSource;
    private final ITrainingDatasetRepository trainingDatasetRepository;

    public TrainingDatasetService(ITrainingDataSource trainingDataSource, ITrainingDatasetRepository trainingDatasetRepository) {
        this.trainingDataSource = trainingDataSource;
        this.trainingDatasetRepository = trainingDatasetRepository;
    }

    @Override
    public List<TrainingExample> getExamples() {
        TrainingDataset trainingDataset = new TrainingDataset(this.trainingDataSource.name(), this.trainingDataSource.getExamples());

        return this.trainingDatasetRepository.findByChecksum(trainingDataset.checksum())
            .orElseGet(() -> this.importDataset(trainingDataset))
            .examples();
    }

    private TrainingDataset importDataset(TrainingDataset trainingDataset) {
        log.info("Importing {} training examples from {} into the database",
            trainingDataset.examples().size(), trainingDataset.source());
        return this.trainingDatasetRepository.save(trainingDataset);
    }
}
