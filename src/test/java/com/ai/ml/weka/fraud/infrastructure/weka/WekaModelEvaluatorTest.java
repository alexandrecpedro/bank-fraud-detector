package com.ai.ml.weka.fraud.infrastructure.weka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.infrastructure.data.InMemoryTrainingDataProvider;

import org.junit.jupiter.api.Test;

import weka.classifiers.trees.J48;

class WekaModelEvaluatorTest {
    private final WekaModelEvaluator evaluator = new WekaModelEvaluator(
        new J48(), new InMemoryTrainingDataProvider(), new WekaTransactionMapper());

    @Test
    void countsEveryExampleExactlyOnce() {
        ModelEvaluation result = this.evaluator.evaluate();

        int counted = result.truePositives() + result.falsePositives()
            + result.trueNegatives() + result.falseNegatives();
        assertThat(counted).isEqualTo(result.totalExamples());
        assertThat(result.accuracy()).isBetween(0.0, 1.0);
    }

    @Test
    void beatsTheBaselineThatAlwaysAnswersTheMajorityClass() {
        ModelEvaluation result = this.evaluator.evaluate();

        // 7 of the 11 examples are fraud, so ZeroR is right 7 times
        assertThat(result.baselineAccuracy()).isCloseTo(7.0 / 11, within(1e-9));
        assertThat(result.accuracy()).isGreaterThan(result.baselineAccuracy());
    }

    @Test
    void ranksFraudBetterThanTheBaseline() {
        ModelEvaluation result = this.evaluator.evaluate();

        assertThat(result.prAuc()).isBetween(0.0, 1.0);
        assertThat(result.baselinePrAuc()).isBetween(0.0, 1.0);
        assertThat(result.prAuc()).isGreaterThan(result.baselinePrAuc());
    }
}
