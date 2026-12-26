package com.ai.ml.weka.fraud.domain.model.analysis;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class FraudAnalysisTest {
    private static final Transaction TRANSACTION = new Transaction(100.0, EOrigin.DOMESTIC);
    private static final Instant ANALYZED_AT = Instant.parse("2026-01-10T12:00:00Z");

    @ParameterizedTest
    @NullSource
    @ValueSource(doubles = {0.0, 0.5, 1.0})
    void acceptsAMissingOrValidProbability(Double probability) {
        FraudAnalysis analysis = analysisWith(probability, List.of());

        assertThat(analysis.fraudProbability()).isEqualTo(probability);
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 1.1, Double.NaN})
    void rejectsAnInvalidProbability(double probability) {
        assertThatThrownBy(() -> analysisWith(probability, List.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("The fraud probability must be between 0 and 1!");
    }

    @Test
    void keepsAnImmutableCopyOfTheReasons() {
        List<EFraudReason> reasons = new ArrayList<>(List.of(EFraudReason.MODEL));

        FraudAnalysis analysis = analysisWith(0.9, reasons);
        reasons.add(EFraudReason.CARD_TESTING);

        assertThat(analysis.reasons()).containsExactly(EFraudReason.MODEL);
        assertThatThrownBy(() -> analysis.reasons().add(EFraudReason.CARD_TESTING))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void createsANewAnalysisFromTheVerdict() {
        FraudVerdict verdict = new FraudVerdict(
            List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT), 0.8);

        FraudAnalysis analysis = FraudAnalysis.of(TRANSACTION, verdict, ANALYZED_AT);

        assertThat(analysis).isEqualTo(new FraudAnalysis(
            null, TRANSACTION, true, ANALYZED_AT, 0.8, verdict.reasons()));
    }

    @Test
    void hasNoVerdictDetailsWhenTheyWereNotStored() {
        FraudAnalysis analysis = new FraudAnalysis(1L, TRANSACTION, true, ANALYZED_AT);

        assertThat(analysis.fraudProbability()).isNull();
        assertThat(analysis.reasons()).isEmpty();
    }

    private static FraudAnalysis analysisWith(Double probability, List<EFraudReason> reasons) {
        return new FraudAnalysis(1L, TRANSACTION, false, ANALYZED_AT, probability, reasons);
    }
}
