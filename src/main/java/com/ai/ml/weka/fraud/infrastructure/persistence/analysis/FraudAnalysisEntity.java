package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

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

    @Column(name = "fraud_probability")
    private Double fraudProbability;

    // Eager because the mapping to the domain happens outside a transaction;
    // the batch size avoids one query per analysis on a page (maximum 100).
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "fraud_analysis_reason", joinColumns = @JoinColumn(name = "analysis_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 40)
    @BatchSize(size = 100)
    private Set<EFraudReason> reasons = new HashSet<>();

    protected FraudAnalysisEntity() {
    }

    static FraudAnalysisEntity fromDomain(FraudAnalysis analysis) {
        FraudAnalysisEntity entity = new FraudAnalysisEntity();
        entity.amount = analysis.transaction().amount();
        entity.origin = analysis.transaction().origin();
        entity.isFraud = analysis.isFraud();
        entity.analyzedAt = analysis.analyzedAt();
        entity.fraudProbability = analysis.fraudProbability();
        entity.reasons.addAll(analysis.reasons());
        return entity;
    }

    FraudAnalysis toDomain() {
        return new FraudAnalysis(
            id, new Transaction(amount, origin), isFraud, analyzedAt,
            fraudProbability, reasons.stream().sorted().toList());
    }
}
