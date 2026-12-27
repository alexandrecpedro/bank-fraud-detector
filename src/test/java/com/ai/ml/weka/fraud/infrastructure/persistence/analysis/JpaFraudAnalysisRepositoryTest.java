package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class JpaFraudAnalysisRepositoryTest {
    private static final Transaction TRANSACTION = new Transaction(5000, EOrigin.INTERNATIONAL);

    private static final Instant ANALYZED_AT = Instant.parse("2026-01-01T10:00:00Z");

    private static final FraudAnalysis ANALYSIS = new FraudAnalysis(
        null, TRANSACTION, true, ANALYZED_AT,
        0.92, List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT));

    private static final FraudAnalysisFilter NO_FILTER =
        new FraudAnalysisFilter(null, null, null, null, null, null);

    @Mock
    private ISpringDataFraudAnalysisRepository springDataFraudAnalysisRepository;

    @InjectMocks
    private JpaFraudAnalysisRepository fraudAnalysisRepository;

    @Captor
    private ArgumentCaptor<FraudAnalysisEntity> entityCaptor;

    @Captor
    private ArgumentCaptor<Pageable> pageableCaptor;

    static Stream<FraudAnalysis> analyses() {
        return Stream.of(
            ANALYSIS,
            new FraudAnalysis(null, TRANSACTION, false, ANALYZED_AT, 0.1, List.of()),
            // rows saved before the verdict details existed
            new FraudAnalysis(null, TRANSACTION, true, ANALYZED_AT));
    }

    @ParameterizedTest
    @MethodSource("analyses")
    void savesAnalysisAsEntity(FraudAnalysis analysis) {
        this.fraudAnalysisRepository.save(analysis);

        verify(this.springDataFraudAnalysisRepository).save(this.entityCaptor.capture());
        assertThat(this.entityCaptor.getValue().toDomain()).isEqualTo(analysis);
    }

    @Test
    void restoresReasonsInDeclarationOrder() {
        FraudAnalysis unordered = new FraudAnalysis(
            null, TRANSACTION, true, ANALYZED_AT,
            0.92, List.of(EFraudReason.CARD_TESTING, EFraudReason.MODEL));

        assertThat(FraudAnalysisEntity.fromDomain(unordered).toDomain().reasons())
            .containsExactly(EFraudReason.MODEL, EFraudReason.CARD_TESTING);
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            ANALYZED_AT, true,  analyzedAt, ASC
            ANALYZED_AT, false, analyzedAt, DESC
            AMOUNT,      true,  amount,     ASC
            AMOUNT,      false, amount,     DESC
            """)
    void findsRequestedPageInRequestedOrder(
        EAnalysisSortField field, boolean ascending, String attribute, Sort.Direction direction) {
        when(this.springDataFraudAnalysisRepository.findAll(
            ArgumentMatchers.<Specification<FraudAnalysisEntity>>any(), this.pageableCaptor.capture()))
            .thenReturn(new PageImpl<>(
                List.of(FraudAnalysisEntity.fromDomain(ANALYSIS)), PageRequest.of(1, 50), 51));

        PagedResult<FraudAnalysis> result = this.fraudAnalysisRepository.find(NO_FILTER, new PageQuery(2, 50, field, ascending));

        assertThat(result).isEqualTo(new PagedResult<>(List.of(ANALYSIS), 2, 50, 51));
        assertThat(this.pageableCaptor.getValue())
            .isEqualTo(PageRequest.of(1, 50, Sort.by(direction, attribute, "id")));
    }

    @Test
    void findsAnalysisById() {
        when(this.springDataFraudAnalysisRepository.findById(1L))
            .thenReturn(Optional.of(FraudAnalysisEntity.fromDomain(ANALYSIS)));

        assertThat(this.fraudAnalysisRepository.findById(1L)).contains(ANALYSIS);
    }

    @Test
    void returnsEmptyWhenAnalysisDoesNotExist() {
        when(this.springDataFraudAnalysisRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(this.fraudAnalysisRepository.findById(99L)).isEmpty();
    }
}
