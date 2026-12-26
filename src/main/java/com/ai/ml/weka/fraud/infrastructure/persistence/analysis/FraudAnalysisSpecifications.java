package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

final class FraudAnalysisSpecifications {
    private static final List<ICriteria> CRITERIA = List.of(
        criteria(FraudAnalysisFilter::origin, (root, builder, origin) ->
            builder.equal(root.get(EAnalysisAttribute.ORIGIN.getLabel()), origin)),
        criteria(FraudAnalysisFilter::isFraud, (root, builder, isFraud) ->
            builder.equal(root.get(EAnalysisAttribute.IS_FRAUD.getLabel()), isFraud)),
        criteria(FraudAnalysisFilter::minAmount, (root, builder, min) ->
            builder.greaterThanOrEqualTo(root.<Double>get(EAnalysisAttribute.AMOUNT.getLabel()), min)),
        criteria(FraudAnalysisFilter::maxAmount, (root, builder, max) ->
            builder.lessThanOrEqualTo(root.<Double>get(EAnalysisAttribute.AMOUNT.getLabel()), max)),
        criteria(FraudAnalysisFilter::from, (root, builder, from) ->
            builder.greaterThanOrEqualTo(root.<Instant>get(EAnalysisAttribute.ANALYZED_AT.getLabel()), from)),
        criteria(FraudAnalysisFilter::to, (root, builder, to) ->
            builder.lessThanOrEqualTo(root.<Instant>get(EAnalysisAttribute.ANALYZED_AT.getLabel()), to)));

    private FraudAnalysisSpecifications() {}

    static Specification<FraudAnalysisEntity> matching(FraudAnalysisFilter filter) {
        return (root, query, builder) -> builder.and(CRITERIA.stream()
            .map(criteria -> criteria.toPredicate(filter, root, builder))
            .flatMap(Optional::stream)
            .toArray(Predicate[]::new));
    }

    private static <T> ICriteria criteria(Function<FraudAnalysisFilter, T> value, ICondition<T> condition) {
        return (filter, root, builder) -> Optional.ofNullable(value.apply(filter))
            .map(informed -> condition.toPredicate(root, builder, informed));
    }

    @FunctionalInterface
    private interface ICriteria {
        Optional<Predicate> toPredicate(FraudAnalysisFilter filter, Root<FraudAnalysisEntity> root, CriteriaBuilder builder);
    }

    @FunctionalInterface
    private interface ICondition<T> {
        Predicate toPredicate(Root<FraudAnalysisEntity> root, CriteriaBuilder builder, T value);
    }
}
