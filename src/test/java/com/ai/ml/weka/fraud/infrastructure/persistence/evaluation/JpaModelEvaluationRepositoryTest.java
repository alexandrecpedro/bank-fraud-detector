package com.ai.ml.weka.fraud.infrastructure.persistence.evaluation;

import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class JpaModelEvaluationRepositoryTest {
    private static final Instant EVALUATED_AT = Instant.parse("2026-12-26T12:00:00Z");
    private static final Long EVALUATION_ID = 1L;
    private static final long TOTAL_ELEMENTS = 1000;

    @Mock
    private ISpringDataModelEvaluationRepository springDataModelEvaluationRepository;

    @InjectMocks
    private JpaModelEvaluationRepository modelEvaluationRepository;

    @Captor
    private ArgumentCaptor<ModelEvaluationEntity> entityCaptor;

    @Captor
    private ArgumentCaptor<Pageable> pageableCaptor;

    static Stream<ModelEvaluationSnapshot> snapshots() {
        return Stream.of(
            new ModelEvaluationSnapshot(EVALUATED_AT,
                new ModelEvaluation(10, 5, 0.8, 0.6, 0.75, 0.75, 0.75, 0.85, 0.4, 3, 1, 5, 1)),
            new ModelEvaluationSnapshot(EVALUATED_AT,
                new ModelEvaluation(10, 5, 0.6, 0.6, null, 0.0, null, null, null, 0, 0, 6, 4))
        );
    }

    @ParameterizedTest
    @MethodSource("snapshots")
    void savesSnapshotAsEntity(ModelEvaluationSnapshot snapshot) {
        when(this.springDataModelEvaluationRepository.save(this.entityCaptor.capture())).then(returnsFirstArg());

        ModelEvaluationSnapshot saved = this.modelEvaluationRepository.save(snapshot);

        assertThat(saved).isEqualTo(snapshot);
        assertThat(this.entityCaptor.getValue().toDomain()).isEqualTo(snapshot);
    }

    @ParameterizedTest
    @MethodSource("snapshots")
    void findsLatestSnapshot(ModelEvaluationSnapshot snapshot) {
        when(this.springDataModelEvaluationRepository.findFirstByOrderByEvaluatedAtDescIdDesc())
            .thenReturn(Optional.of(ModelEvaluationEntity.fromDomain(snapshot)));

        assertThat(this.modelEvaluationRepository.findLatest()).contains(snapshot);
    }

    @Test
    void returnsEmptyWhenNothingWasEvaluated() {
        when(this.springDataModelEvaluationRepository.findFirstByOrderByEvaluatedAtDescIdDesc()).thenReturn(Optional.empty());

        assertThat(this.modelEvaluationRepository.findLatest()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("snapshots")
    void findsSnapshotById(ModelEvaluationSnapshot snapshot) {
        when(this.springDataModelEvaluationRepository.findById(EVALUATION_ID))
            .thenReturn(Optional.of(ModelEvaluationEntity.fromDomain(snapshot)));

        assertThat(this.modelEvaluationRepository.findById(EVALUATION_ID)).contains(snapshot);
    }

    @Test
    void returnsEmptyWhenTheIdDoesNotExist() {
        when(this.springDataModelEvaluationRepository.findById(EVALUATION_ID)).thenReturn(Optional.empty());

        assertThat(this.modelEvaluationRepository.findById(EVALUATION_ID)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"1, 20", "2, 1", "3, 50"})
    void findsAPageOrderedFromTheNewest(int page, int size) {
        List<ModelEvaluationSnapshot> snapshots = snapshots().toList();
        List<ModelEvaluationEntity> entities = snapshots.stream()
            .map(ModelEvaluationEntity::fromDomain)
            .toList();
        when(this.springDataModelEvaluationRepository.findAll(this.pageableCaptor.capture()))
            .thenReturn(new PageImpl<>(entities, PageRequest.of(page - 1, size), TOTAL_ELEMENTS));

        PagedResult<ModelEvaluationSnapshot> result =
            this.modelEvaluationRepository.findAll(new PageWindow(page, size));

        assertThat(result).isEqualTo(new PagedResult<>(snapshots, page, size, TOTAL_ELEMENTS));
        assertThat(this.pageableCaptor.getValue())
            .isEqualTo(PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "evaluatedAt", "id")));
    }
}
