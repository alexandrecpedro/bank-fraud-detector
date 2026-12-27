package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysis;
import com.ai.ml.weka.fraud.domain.model.analysis.FraudAnalysisFilter;
import com.ai.ml.weka.fraud.domain.model.paging.PageQuery;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;

/** Read-only access to the analysis history. */
public interface IFraudAnalysisQuery {
    PagedResult<FraudAnalysis> findAnalyses(FraudAnalysisFilter fraudAnalysisFilter, PageQuery pageQuery);

    FraudAnalysis findAnalysisById(long id);
}
