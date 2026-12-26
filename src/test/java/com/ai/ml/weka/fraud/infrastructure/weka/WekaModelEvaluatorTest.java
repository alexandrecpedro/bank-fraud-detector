package com.ai.ml.weka.fraud.infrastructure.weka;

import static org.assertj.core.api.Assertions.assertThat;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.infrastructure.data.InMemoryTrainingDataProvider;

import org.junit.jupiter.api.Test;

import weka.classifiers.trees.J48;

class WekaModelEvaluatorTest {

    private final WekaModelEvaluator evaluator = new WekaModelEvaluator(
            new J48(), new InMemoryTrainingDataProvider(), new WekaTransactionMapper());

    @Test
    void countsEveryExampleExactlyOnce() {
        ModelEvaluation result = evaluator.evaluate();

        int counted = result.truePositives() + result.falsePositives()
                + result.trueNegatives() + result.falseNegatives();
        assertThat(counted).isEqualTo(result.totalExamples());
        assertThat(result.accuracy()).isBetween(0.0, 1.0);
    }
}
