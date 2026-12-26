package com.ai.ml.weka.fraud.infrastructure.data;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

public class CsvTrainingDataProviderTest {
    @Test
    void readsTheSameExamplesAsTheInMemoryProvider() {
        var provider = new CsvTrainingDataProvider(
            new WekaTrainingDataReader(), new ClassPathResource("data/transactions.csv"));

        assertThat(provider.getExamples())
            .containsExactlyInAnyOrderElementsOf(new InMemoryTrainingDataProvider().getExamples());
    }
}
