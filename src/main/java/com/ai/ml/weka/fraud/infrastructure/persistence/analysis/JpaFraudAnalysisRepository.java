package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import com.ai.ml.weka.fraud.application.port.out.IFraudAnalysisRepository;
import com.ai.ml.weka.fraud.domain.model.analysis.EAnalysisSortField;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;

@Repository
public class JpaFraudAnalysisRepository implements IFraudAnalysisRepository {
    private static final Map<EAnalysisSortField, String> SORT_ATTRIBUTES = Map.of(
        EAnalysisSortField.ANALYZED_AT, EAnalysisAttribute.ANALYZED_AT.getLabel(),
        EAnalysisSortField.AMOUNT, EAnalysisAttribute.AMOUNT.getLabel());

    private static final Map<Boolean, Sort.Direction> SORT_DIRECTIONS = Map.of(
        true, Sort.Direction.ASC,
        false, Sort.Direction.DESC);

    private final IFraudAnalysisEntityRepository fraudAnalysisEntityRepository;

    public JpaFraudAnalysisRepository(IFraudAnalysisEntityRepository fraudAnalysisEntityRepository) {
        this.fraudAnalysisEntityRepository = fraudAnalysisEntityRepository;
    }

    @Override
    public void save(FraudAnalysis fraudAnalysis) {
        this.fraudAnalysisEntityRepository.save(FraudAnalysisEntity.fromDomain(fraudAnalysis));
    }

    @Override
    public PagedResult<FraudAnalysis> find(FraudAnalysisFilter fraudAnalysisFilter, PageQuery pageQuery) {
        Page<FraudAnalysisEntity> page = this.fraudAnalysisEntityRepository.findAll(
            FraudAnalysisSpecifications.matching(fraudAnalysisFilter), toPageable(pageQuery)
        );

        return new PagedResult<>(
            page.getContent().stream().map(FraudAnalysisEntity::toDomain).toList(),
            pageQuery.page(),
            pageQuery.size(),
            page.getTotalElements()
        );
    }

    @Override
    public Optional<FraudAnalysis> findById(long id) {
        return this.fraudAnalysisEntityRepository.findById(id)
            .map(FraudAnalysisEntity::toDomain);
    }

    private static PageRequest toPageable(PageQuery pageQuery) {
        Sort.Direction direction = SORT_DIRECTIONS.getOrDefault(pageQuery.ascending(), Sort.Direction.ASC);
        Sort sort = Sort.by(direction, SORT_ATTRIBUTES.get(pageQuery.analysisSortField()), EAnalysisAttribute.ID.getLabel());

        return PageRequest.of(pageQuery.page() - 1, pageQuery.size(), sort);
    }
}
