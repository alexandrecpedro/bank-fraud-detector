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

    @Column(name = "pr_auc")
    private Double prAuc;

    @Column(name = "baseline_pr_auc")
    private Double baselinePrAuc;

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
        ModelEvaluation evaluation = snapshot.modelEvaluation();
        ModelEvaluationEntity modelEvaluationEntity = new ModelEvaluationEntity();
        modelEvaluationEntity.evaluatedAt = snapshot.evaluatedAt();
        modelEvaluationEntity.totalExamples = evaluation.totalExamples();
        modelEvaluationEntity.folds = evaluation.folds();
        modelEvaluationEntity.accuracy = evaluation.accuracy();
        modelEvaluationEntity.baselineAccuracy = evaluation.baselineAccuracy();
        modelEvaluationEntity.precision = evaluation.precision();
        modelEvaluationEntity.recall = evaluation.recall();
        modelEvaluationEntity.f1Score = evaluation.f1Score();
        modelEvaluationEntity.prAuc = evaluation.prAuc();
        modelEvaluationEntity.baselinePrAuc = evaluation.baselinePrAuc();
        modelEvaluationEntity.truePositives = evaluation.truePositives();
        modelEvaluationEntity.falsePositives = evaluation.falsePositives();
        modelEvaluationEntity.trueNegatives = evaluation.trueNegatives();
        modelEvaluationEntity.falseNegatives = evaluation.falseNegatives();
        return modelEvaluationEntity;
    }

    ModelEvaluationSnapshot toDomain() {
        return new ModelEvaluationSnapshot(id, evaluatedAt, new ModelEvaluation(
            totalExamples,
            folds,
            accuracy,
            baselineAccuracy,
            precision,
            recall,
            f1Score,
            prAuc,
            baselinePrAuc,
            truePositives,
            falsePositives,
            trueNegatives,
            falseNegatives));
    }
}
