package com.ai.ml.weka.fraud.infrastructure.persistence.evaluation;

import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluation;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "model_evaluation")
public class ModelEvaluationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    @Column(name = "total_examples", nullable = false)
    private int totalExamples;

    @Column(nullable = false)
    private int folds;

    private Double accuracy;

    @Column(name = "baseline_accuracy")
    private Double baselineAccuracy;

    @Column(name = "precision_score")
    private Double precision;

    @Column(name = "recall_score")
    private Double recall;

    @Column(name = "f1_score")
    private Double f1Score;

    @Column(name = "true_positives", nullable = false)
    private int truePositives;

    @Column(name = "false_positives", nullable = false)
    private int falsePositives;

    @Column(name = "true_negatives", nullable = false)
    private int trueNegatives;

    @Column(name = "false_negatives", nullable = false)
    private int falseNegatives;

    protected ModelEvaluationEntity() {
    }

    static ModelEvaluationEntity fromDomain(ModelEvaluationSnapshot snapshot) {
        ModelEvaluation evaluation = snapshot.evaluation();
        ModelEvaluationEntity entity = new ModelEvaluationEntity();
        entity.evaluatedAt = snapshot.evaluatedAt();
        entity.totalExamples = evaluation.totalExamples();
        entity.folds = evaluation.folds();
        entity.accuracy = evaluation.accuracy();
        entity.baselineAccuracy = evaluation.baselineAccuracy();
        entity.precision = evaluation.precision();
        entity.recall = evaluation.recall();
        entity.f1Score = evaluation.f1Score();
        entity.truePositives = evaluation.truePositives();
        entity.falsePositives = evaluation.falsePositives();
        entity.trueNegatives = evaluation.trueNegatives();
        entity.falseNegatives = evaluation.falseNegatives();
        return entity;
    }

    ModelEvaluationSnapshot toDomain() {
        return new ModelEvaluationSnapshot(evaluatedAt, new ModelEvaluation(
            totalExamples,
            folds,
            accuracy,
            baselineAccuracy,
            precision,
            recall,
            f1Score,
            truePositives,
            falsePositives,
            trueNegatives,
            falseNegatives));
    }
}
