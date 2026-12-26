package com.ai.ml.weka.fraud.infrastructure.data;

import com.ai.ml.weka.fraud.application.port.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import weka.core.converters.CSVLoader;

import java.util.List;

@Component
@ConditionalOnProperty(name = "fraud.model.training-source", havingValue = "csv")
public class CsvTrainingDataProvider implements ITrainingDataProvider {
    private final WekaTrainingDataReader wekaTrainingDataReader;
    private final Resource trainingData;

    public CsvTrainingDataProvider(
        WekaTrainingDataReader wekaTrainingDataReader,
        @Value("${fraud.model.training-data:classpath:data/transactions.csv}") Resource trainingData) {
        this.wekaTrainingDataReader = wekaTrainingDataReader;
        this.trainingData = trainingData;
    }

    @Override
    public List<TrainingExample> getExamples() {
        return this.wekaTrainingDataReader.read(this.trainingData, new CSVLoader());
    }
}
