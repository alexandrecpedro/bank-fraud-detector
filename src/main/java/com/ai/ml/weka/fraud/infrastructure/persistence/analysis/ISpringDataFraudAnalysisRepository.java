package com.ai.ml.weka.fraud.infrastructure.persistence.analysis;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ISpringDataFraudAnalysisRepository extends JpaRepository<FraudAnalysisEntity, Long>,
    JpaSpecificationExecutor<FraudAnalysisEntity> {
}
