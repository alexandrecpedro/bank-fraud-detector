package com.ai.ml.weka.fraud.infrastructure.persistence.training;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class JpaTrainingDatasetRepositoryTest {
    private static final TrainingDataset DATASET = new TrainingDataset("transactions.arff", List.of(
        new TrainingExample(new Transaction(5000, EOrigin.INTERNATIONAL), true),
        new TrainingExample(new Transaction(100, EOrigin.DOMESTIC), false)
    ));

    @Mock
    private ITrainingDatasetEntityRepository trainingDatasetEntityRepository;

    @InjectMocks
    private JpaTrainingDatasetRepository repository;

    @Captor
    private ArgumentCaptor<TrainingDatasetEntity> entityCaptor;

    @Test
    void savesDatasetAsEntity() {
        when(this.trainingDatasetEntityRepository.save(this.entityCaptor.capture())).then(returnsFirstArg());

        TrainingDataset saved = this.repository.save(DATASET);

        assertThat(saved).isEqualTo(DATASET);
        assertThat(this.entityCaptor.getValue().toDomain()).isEqualTo(DATASET);
    }

    @Test
    void findsDatasetByChecksum() {
        when(this.trainingDatasetEntityRepository.findByChecksum(DATASET.checksum()))
            .thenReturn(Optional.of(TrainingDatasetEntity.fromDomain(DATASET)));

        assertThat(this.repository.findByChecksum(DATASET.checksum())).contains(DATASET);
    }

    @Test
    void returnsEmptyWhenChecksumIsUnknown() {
        when(this.trainingDatasetEntityRepository.findByChecksum("unknown")).thenReturn(Optional.empty());

        assertThat(this.repository.findByChecksum("unknown")).isEmpty();
    }
}
