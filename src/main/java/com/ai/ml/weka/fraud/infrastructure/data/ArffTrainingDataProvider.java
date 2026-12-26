package com.ai.ml.weka.fraud.infrastructure.data;

import com.ai.ml.weka.fraud.application.port.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import weka.core.converters.ArffLoader;

import java.util.List;

@Component
@ConditionalOnProperty(name = "fraud.model.training-source", havingValue = "arff", matchIfMissing = true)
public class ArffTrainingDataProvider implements ITrainingDataProvider {
    private final WekaTrainingDataReader wekaTrainingDataReader;
    private final Resource trainingData;

    public ArffTrainingDataProvider(
        WekaTrainingDataReader wekaTrainingDataReader,
        @Value("${fraud.model.training-data:classpath:data/transactions.arff}") Resource trainingData) {
        this.wekaTrainingDataReader = wekaTrainingDataReader;
        this.trainingData = trainingData;
    }

    @Override
    public List<TrainingExample> getExamples() {
        return this.wekaTrainingDataReader.read(this.trainingData, new ArffLoader());
    }
}
