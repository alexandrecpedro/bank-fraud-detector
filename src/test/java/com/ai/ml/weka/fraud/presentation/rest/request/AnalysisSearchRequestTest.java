package com.ai.ml.weka.fraud.presentation.rest.request;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class AnalysisSearchRequestTest {
    @Test
    void appliesDefaultsWhenNothingIsInformed() {
        AnalysisSearchRequest request = new AnalysisSearchRequest(
            null, null, null, null, null, null, null, null, null);

        assertThat(request.toPageQuery())
            .isEqualTo(new PageQuery(1, 20, EAnalysisSortField.ANALYZED_AT, false));
        assertThat(request.toFilter())
            .isEqualTo(new FraudAnalysisFilter(null, null, null, null, null, null));
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            'analyzedAt',      ANALYZED_AT, true
            'analyzedAt,asc',  ANALYZED_AT, true
            'analyzedAt,desc', ANALYZED_AT, false
            'amount',          AMOUNT,      true
            'amount,asc',      AMOUNT,      true
            'amount,desc',     AMOUNT,      false
            """)
    void convertsSortIntoPageQuery(String sort, EAnalysisSortField field, boolean ascending) {
        AnalysisSearchRequest request = new AnalysisSearchRequest(
            null, null, null, null, null, null, 2, 50, sort);

        assertThat(request.toPageQuery()).isEqualTo(new PageQuery(2, 50, field, ascending));
    }

    @Test
    void convertsAllFieldsIntoFilter() {
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant to = Instant.parse("2026-12-31T23:59:59Z");
        AnalysisSearchRequest request = new AnalysisSearchRequest(
            EOrigin.DOMESTIC, true, 10.0, 500.0, from, to, null, null, null);

        assertThat(request.toFilter())
            .isEqualTo(new FraudAnalysisFilter(EOrigin.DOMESTIC, true, 10.0, 500.0, from, to));
    }
}
