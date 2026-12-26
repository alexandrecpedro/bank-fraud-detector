package com.ai.ml.weka.fraud.application.port;

import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;

import java.util.List;

public interface ITrainingDataSource {
    String name();

    List<TrainingExample> getExamples();
}
