package com.ai.ml.weka.fraud.domain.model.analysis;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class FraudAnalysisFilterTest {
    @ParameterizedTest
    @CsvSource(textBlock = """
            ,    ,     ,                     ,
            10,  ,     ,                     ,
            ,    10,   ,                     ,
            10,  10,   ,                     ,
            1,   10,   2026-01-01T00:00:00Z, 2026-12-31T00:00:00Z
            ,    ,     2026-01-01T00:00:00Z, 2026-01-01T00:00:00Z
            ,    ,     2026-01-01T00:00:00Z,
            ,    ,     ,                     2026-01-01T00:00:00Z
            """)
    void acceptsOpenAndOrderedRanges(Double minAmount, Double maxAmount, Instant from, Instant to) {
        assertThatCode(() -> new FraudAnalysisFilter(null, null, minAmount, maxAmount, from, to))
            .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            10, 1, ,                     ,                     INVALID_AMOUNT_RANGE
            ,   , 2026-12-31T00:00:00Z, 2026-01-01T00:00:00Z, INVALID_DATE_RANGE
            """)
    void rejectsInvertedRanges(Double minAmount, Double maxAmount, Instant from, Instant to, EErrorMessage error) {
        assertThatThrownBy(() -> new FraudAnalysisFilter(null, null, minAmount, maxAmount, from, to))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(error.message());
    }
}
