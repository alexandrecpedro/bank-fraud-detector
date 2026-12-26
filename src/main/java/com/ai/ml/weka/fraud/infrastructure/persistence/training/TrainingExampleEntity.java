package com.ai.ml.weka.fraud.infrastructure.persistence.training;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import jakarta.persistence.*;

@Entity
@Table(name = "training_example")
public class TrainingExampleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private double amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EOrigin origin;

    @Column(name = "is_fraud", nullable = false)
    private boolean isFraud;

    protected TrainingExampleEntity() {
    }

    static TrainingExampleEntity fromDomain(TrainingExample example) {
        TrainingExampleEntity entity = new TrainingExampleEntity();
        entity.amount = example.transaction().amount();
        entity.origin = example.transaction().origin();
        entity.isFraud = example.isFraud();
        return entity;
    }

    TrainingExample toDomain() {
        return TrainingExample.builder()
            .withAmount(amount)
            .withOrigin(origin)
            .withFraud(isFraud)
            .build();
    }
}
