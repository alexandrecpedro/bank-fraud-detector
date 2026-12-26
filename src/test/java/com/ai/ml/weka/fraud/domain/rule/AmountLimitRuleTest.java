package com.ai.ml.weka.fraud.domain.rule;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AmountLimitRuleTest {
    private static final Map<EOrigin, Double> LIMITS = Map.of(
        EOrigin.INTERNATIONAL, 10_000.0,
        EOrigin.DOMESTIC, 20_000.0);

    private final AmountLimitRule rule = new AmountLimitRule(LIMITS);

    @ParameterizedTest
    @CsvSource({
        "INTERNATIONAL, 9999.99,  false",
        "INTERNATIONAL, 10000,    false",
        "INTERNATIONAL, 10000.01, true",
        "DOMESTIC,      15000,    false",
        "DOMESTIC,      20000,    false",
        "DOMESTIC,      20000.01, true"
    })
    void flagsOnlyAmountsAboveTheOriginLimit(EOrigin origin, double amount, boolean expected) {
        assertThat(rule.matches(new Transaction(amount, origin))).isEqualTo(expected);
    }

    static Stream<Arguments> invalidLimits() {
        return Stream.of(
            Arguments.of(Map.of(EOrigin.DOMESTIC, 20_000.0),
                "Every origin needs an amount limit!"),
            Arguments.of(Map.of(EOrigin.INTERNATIONAL, 0.0, EOrigin.DOMESTIC, 20_000.0),
                "Amount limits must be positive numbers!"),
            Arguments.of(Map.of(EOrigin.INTERNATIONAL, 10_000.0, EOrigin.DOMESTIC, Double.NaN),
                "Amount limits must be positive numbers!"));
    }

    @ParameterizedTest
    @MethodSource("invalidLimits")
    void rejectsInvalidLimits(Map<EOrigin, Double> limits, String message) {
        assertThatThrownBy(() -> new AmountLimitRule(limits))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(message);
    }

    @Test
    void ignoresChangesMadeToTheOriginalMap() {
        Map<EOrigin, Double> mutableLimits = new EnumMap<>(LIMITS);
        AmountLimitRule copied = new AmountLimitRule(mutableLimits);

        mutableLimits.clear();

        assertThat(copied.matches(new Transaction(10_000.01, EOrigin.INTERNATIONAL))).isTrue();
    }

    @Test
    void reportsItsReason() {
        assertThat(rule.reason()).isEqualTo(EFraudReason.AMOUNT_ABOVE_LIMIT);
    }
}
