package com.ai.ml.weka.fraud.domain.model.analysis;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class FraudThresholdTest {
    @ParameterizedTest
    @ValueSource(doubles = {0.01, 0.5, 1.0})
    void acceptsAValueInsideTheRange(double value) {
        assertThat(new FraudThreshold(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.1, 1.01, Double.NaN})
    void rejectsAValueOutsideTheRange(double value) {
        assertThatThrownBy(() -> new FraudThreshold(value))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("fraud threshold");
    }

    @ParameterizedTest
    @CsvSource({
        "0.49, false",
        "0.50, true",
        "0.51, true"
    })
    void isReachedFromTheThresholdUpwards(double probability, boolean expected) {
        assertThat(new FraudThreshold(0.5).isReachedBy(probability)).isEqualTo(expected);
    }
}
