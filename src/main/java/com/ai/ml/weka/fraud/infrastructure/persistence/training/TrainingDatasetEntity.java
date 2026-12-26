package com.ai.ml.weka.fraud.infrastructure.persistence.training;

import com.ai.ml.weka.fraud.domain.model.training.TrainingDataset;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "training_dataset")
public class TrainingDatasetEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String source;

    @Column(nullable = false, length = 64, unique = true)
    private String checksum;

    @Column(name = "imported_at", nullable = false)
    private Instant importedAt;

    @OneToMany(cascade = CascadeType.ALL)
    @JoinColumn(name = "dataset_id", nullable = false, updatable = false)
    @OrderBy("id")
    private List<TrainingExampleEntity> examples;

    protected TrainingDatasetEntity() {
    }

    static TrainingDatasetEntity fromDomain(TrainingDataset dataset) {
        TrainingDatasetEntity entity = new TrainingDatasetEntity();
        entity.source = dataset.source();
        entity.checksum = dataset.checksum();
        entity.importedAt = Instant.now();
        entity.examples = dataset.examples().stream()
            .map(TrainingExampleEntity::fromDomain)
            .toList();
        return entity;
    }

    TrainingDataset toDomain() {
        return new TrainingDataset(source, examples.stream()
            .map(TrainingExampleEntity::toDomain)
            .toList());
    }
}
