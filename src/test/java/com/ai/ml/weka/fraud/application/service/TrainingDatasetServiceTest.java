package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.out.ITrainingDataSource;
import com.ai.ml.weka.fraud.application.port.out.ITrainingDatasetRepository;
import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TrainingDatasetServiceTest {
    private static final String SOURCE = "transactions.arff";
    private static final List<TrainingExample> FILE_EXAMPLES =
        List.of(example(100.0, false), example(50000.0, true));
    private static final TrainingDataset FILE_DATASET = new TrainingDataset(SOURCE, FILE_EXAMPLES);

    @Mock
    private ITrainingDataSource trainingDataSource;

    @Mock
    private ITrainingDatasetRepository trainingDatasetRepository;

    @InjectMocks
    private TrainingDatasetService trainingDatasetService;

    @BeforeEach
    void stubSource() {
        when(this.trainingDataSource.name()).thenReturn(SOURCE);
        when(this.trainingDataSource.getExamples()).thenReturn(FILE_EXAMPLES);
    }

    @Test
    void importsTheDatasetWhenTheChecksumIsUnknown() {
        TrainingDataset saved = new TrainingDataset(SOURCE, List.of(example(1.0, true)));
        when(this.trainingDatasetRepository.findByChecksum(FILE_DATASET.checksum())).thenReturn(Optional.empty());
        when(this.trainingDatasetRepository.save(FILE_DATASET)).thenReturn(saved);

        assertThat(this.trainingDatasetService.getExamples()).isEqualTo(saved.examples());
    }

    @Test
    void reusesTheStoredDatasetWhenTheChecksumIsKnown() {
        TrainingDataset stored = new TrainingDataset("old.arff", List.of(example(2.0, false)));
        when(this.trainingDatasetRepository.findByChecksum(FILE_DATASET.checksum())).thenReturn(Optional.of(stored));

        assertThat(this.trainingDatasetService.getExamples()).isEqualTo(stored.examples());
        verify(this.trainingDatasetRepository, never()).save(any());
    }

    private static TrainingExample example(double amount, boolean isFraud) {
        return TrainingExample.builder()
            .withAmount(amount)
            .withOrigin(EOrigin.DOMESTIC)
            .withFraud(isFraud)
            .build();
    }
}
