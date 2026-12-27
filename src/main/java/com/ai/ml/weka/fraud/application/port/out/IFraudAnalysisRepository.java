package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;

import java.util.Optional;

public interface IFraudAnalysisRepository {
    void save(FraudAnalysis analysis);

    PagedResult<FraudAnalysis> find(FraudAnalysisFilter fraudAnalysisFilter, PageQuery pageQuery);

    Optional<FraudAnalysis> findById(long id);
}
