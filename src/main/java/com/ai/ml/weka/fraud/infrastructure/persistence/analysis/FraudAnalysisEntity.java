package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.Transaction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "fraud_analysis")
public class FraudAnalysisEntity {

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

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    protected FraudAnalysisEntity() {
    }

    static FraudAnalysisEntity fromDomain(FraudAnalysis analysis) {
        FraudAnalysisEntity entity = new FraudAnalysisEntity();
        entity.amount = analysis.transaction().amount();
        entity.origin = analysis.transaction().origin();
        entity.isFraud = analysis.isFraud();
        entity.analyzedAt = analysis.analyzedAt();
        return entity;
    }

    FraudAnalysis toDomain() {
        return new FraudAnalysis(id, new Transaction(amount, origin), isFraud, analyzedAt);
    }
}
