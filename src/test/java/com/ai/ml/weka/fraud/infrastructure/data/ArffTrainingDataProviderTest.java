package com.ai.ml.weka.fraud.infrastructure.data;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

public class ArffTrainingDataProviderTest {
    @Test
    void readsTheSameExamplesAsTheInMemoryProvider() {
        var provider = new ArffTrainingDataProvider(
            new WekaTrainingDataReader(), new ClassPathResource("data/transactions.arff"));

        assertThat(provider.getExamples())
            .containsExactlyInAnyOrderElementsOf(new InMemoryTrainingDataProvider().getExamples());
    }
}
