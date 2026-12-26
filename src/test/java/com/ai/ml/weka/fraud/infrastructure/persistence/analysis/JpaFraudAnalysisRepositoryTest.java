package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class JpaFraudAnalysisRepositoryTest {
    private static final FraudAnalysis ANALYSIS = new FraudAnalysis(
        null, new Transaction(5000, EOrigin.INTERNATIONAL), true,
        Instant.parse("2026-01-01T10:00:00Z")
    );

    private static final FraudAnalysisFilter NO_FILTER =
        new FraudAnalysisFilter(null, null, null, null, null, null);

    @Mock
    private ISpringDataFraudAnalysisRepository springDataRepository;

    @InjectMocks
    private JpaFraudAnalysisRepository repository;

    @Captor
    private ArgumentCaptor<FraudAnalysisEntity> entityCaptor;

    @Captor
    private ArgumentCaptor<Pageable> pageableCaptor;

    @Test
    void savesAnalysisAsEntity() {
        repository.save(ANALYSIS);

        verify(springDataRepository).save(entityCaptor.capture());
        assertThat(entityCaptor.getValue().toDomain()).isEqualTo(ANALYSIS);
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
        when(springDataRepository.findAll(
            ArgumentMatchers.<Specification<FraudAnalysisEntity>>any(), pageableCaptor.capture()))
            .thenReturn(new PageImpl<>(
                List.of(FraudAnalysisEntity.fromDomain(ANALYSIS)), PageRequest.of(1, 50), 51));

        PagedResult<FraudAnalysis> result = repository.find(NO_FILTER, new PageQuery(2, 50, field, ascending));

        assertThat(result).isEqualTo(new PagedResult<>(List.of(ANALYSIS), 2, 50, 51));
        assertThat(pageableCaptor.getValue())
            .isEqualTo(PageRequest.of(1, 50, Sort.by(direction, attribute, "id")));
    }

    @Test
    void findsAnalysisById() {
        when(springDataRepository.findById(1L))
            .thenReturn(Optional.of(FraudAnalysisEntity.fromDomain(ANALYSIS)));

        assertThat(repository.findById(1L)).contains(ANALYSIS);
    }

    @Test
    void returnsEmptyWhenAnalysisDoesNotExist() {
        when(springDataRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(repository.findById(99L)).isEmpty();
    }
}
