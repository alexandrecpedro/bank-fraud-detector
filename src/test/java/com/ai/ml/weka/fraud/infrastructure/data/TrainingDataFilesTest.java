package com.ai.ml.weka.fraud.infrastructure.data;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

public class TrainingDataFilesTest {
    private final WekaTrainingDataReader wekaTrainingDataReader = new WekaTrainingDataReader();

    @Test
    void arffAndCsvHoldTheSameExamplesInTheSameOrder() {
        var arff = new ArffTrainingDataProvider(
            this.wekaTrainingDataReader, new ClassPathResource("data/transactions.arff"));
        var csv = new CsvTrainingDataProvider(
            this.wekaTrainingDataReader, new ClassPathResource("data/transactions.csv"));

        assertThat(arff.getExamples())
            .isNotEmpty()
            .containsExactlyElementsOf(csv.getExamples());
    }
}
