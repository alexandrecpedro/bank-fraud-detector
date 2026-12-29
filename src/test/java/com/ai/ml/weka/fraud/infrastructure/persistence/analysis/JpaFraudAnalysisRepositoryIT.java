package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.application.port.out.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
public class JpaFraudAnalysisRepositoryIT {
    private static final Instant ANALYZED_AT = Instant.parse("2026-01-01T10:00:00Z");

    private static final FraudAnalysisFilter NO_FILTER =
        new FraudAnalysisFilter(null, null, null, null, null, null);

    private static final FraudAnalysis FRAUD = new FraudAnalysis(
        null, new Transaction(9000, EOrigin.INTERNATIONAL), true, ANALYZED_AT,
        0.92, List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT, EFraudReason.CARD_TESTING));

    private static final FraudAnalysis LEGITIMATE = new FraudAnalysis(
        null, new Transaction(100, EOrigin.DOMESTIC), false, ANALYZED_AT, 0.1, List.of());

    // rows saved before the verdict details existed
    private static final FraudAnalysis WITHOUT_DETAILS = new FraudAnalysis(
        null, new Transaction(5000, EOrigin.INTERNATIONAL), true, ANALYZED_AT);

    @Autowired
    private IFraudAnalysisRepository fraudAnalysisRepository;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void setUp() {
        this.jdbcClient.sql("DELETE FROM fraud_analysis").update();
    }

    static Stream<FraudAnalysis> analyses() {
        return Stream.of(FRAUD, LEGITIMATE, WITHOUT_DETAILS);
    }

    @ParameterizedTest
    @MethodSource("analyses")
    void restoresSavedAnalysis(FraudAnalysis analysis) {
        this.fraudAnalysisRepository.save(analysis);

        FraudAnalysis stored = findPage(1).content().getFirst();

        assertThat(this.fraudAnalysisRepository.findById(stored.id())).hasValueSatisfying(found ->
            assertThat(found)
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(analysis));
    }

    @Test
    void paginatesAnalysesWithoutDuplicatingThemByReason() {
        analyses().forEach(this.fraudAnalysisRepository::save);

        PagedResult<FraudAnalysis> result = findPage(2);

        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.content())
            .usingRecursiveFieldByFieldElementComparatorIgnoringFields("id")
            .containsExactly(LEGITIMATE, WITHOUT_DETAILS);
    }

    private PagedResult<FraudAnalysis> findPage(int size) {
        return this.fraudAnalysisRepository.find(NO_FILTER, new PageQuery(1, size, EAnalysisSortField.AMOUNT, true));
    }
}
