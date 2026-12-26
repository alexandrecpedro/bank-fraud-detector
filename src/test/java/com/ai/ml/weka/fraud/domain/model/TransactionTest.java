package com.ai.ml.weka.fraud.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.ai.ml.weka.fraud.domain.model.EOrigin.DOMESTIC;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class TransactionTest {
    @ParameterizedTest
    @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
    void rejectsInvalidAmount(double amount) {
        assertThatThrownBy(() -> new Transaction(amount, DOMESTIC))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test
    void rejectsMissingOrigin() {
        assertThatThrownBy(() -> new Transaction(10, null))
                .isInstanceOf(NullPointerException.class);
    }
}
