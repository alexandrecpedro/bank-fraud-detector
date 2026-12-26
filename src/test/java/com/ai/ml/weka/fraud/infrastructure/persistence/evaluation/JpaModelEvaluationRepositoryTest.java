package com.ai.ml.weka.fraud.infrastructure.persistence.evaluation;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class JpaModelEvaluationRepositoryTest {
    private static final Instant EVALUATED_AT = Instant.parse("2026-12-26T12:00:00Z");

    @Mock
    private ISpringDataModelEvaluationRepository springDataModelEvaluationRepository;

    @InjectMocks
    private JpaModelEvaluationRepository modelEvaluationRepository;

    @Captor
    private ArgumentCaptor<ModelEvaluationEntity> entityCaptor;

    static Stream<ModelEvaluationSnapshot> snapshots() {
        return Stream.of(
            new ModelEvaluationSnapshot(EVALUATED_AT,
                new ModelEvaluation(10, 5, 0.8, 0.6, 0.75, 0.75, 0.75, 3, 1, 5, 1)),
            new ModelEvaluationSnapshot(EVALUATED_AT,
                new ModelEvaluation(10, 5, 0.6, 0.6, null, 0.0, null, 0, 0, 6, 4))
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
}
