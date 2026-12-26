package com.ai.ml.weka.fraud.domain.rule;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class CardTestingRuleTest {
    private final CardTestingRule rule = new CardTestingRule(1.0);

    @ParameterizedTest
    @CsvSource({
        "DOMESTIC,      0,    true",
        "DOMESTIC,      0.99, true",
        "DOMESTIC,      1,    true",
        "DOMESTIC,      1.01, false",
        "INTERNATIONAL, 1,    true",
        "INTERNATIONAL, 50,   false"
    })
    void flagsAmountsUpToTheThresholdForAnyOrigin(EOrigin origin, double amount, boolean expected) {
        assertThat(rule.matches(new Transaction(amount, origin))).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsAnInvalidThreshold(double threshold) {
        assertThatThrownBy(() -> new CardTestingRule(threshold))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Card testing amount must be a positive number!");
    }

    @Test
    void reportsItsReason() {
        assertThat(rule.reason()).isEqualTo(EFraudReason.CARD_TESTING);
    }
}
