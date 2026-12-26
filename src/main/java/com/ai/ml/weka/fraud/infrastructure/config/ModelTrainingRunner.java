package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.application.service.ModelTrainingService;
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
    private final ModelTrainingService modelTrainingService;

    public ModelTrainingRunner(ModelTrainingService modelTrainingService) {
        this.modelTrainingService = modelTrainingService;
    }

    @Override
    public void run(@NonNull ApplicationArguments args) {
        try {
            this.modelTrainingService.startTraining();
        } catch (TrainingInProgressException ex) {
            log.info("Startup training skipped: {}", ex.getMessage());
        }
    }
}
