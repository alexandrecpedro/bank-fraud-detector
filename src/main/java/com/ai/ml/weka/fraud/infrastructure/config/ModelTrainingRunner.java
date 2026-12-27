package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.application.port.in.IModelTrainer;
import com.ai.ml.weka.fraud.domain.exception.TrainingInProgressException;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class ModelTrainingRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ModelTrainingRunner.class);
    private final IModelTrainer modelTrainer;

    public ModelTrainingRunner(IModelTrainer modelTrainer) {
        this.modelTrainer = modelTrainer;
    }

    @Override
    public void run(@NonNull ApplicationArguments args) {
        try {
            this.modelTrainer.startTraining();
        } catch (TrainingInProgressException ex) {
            log.info("Startup training skipped: {}", ex.getMessage());
        }
    }
}
