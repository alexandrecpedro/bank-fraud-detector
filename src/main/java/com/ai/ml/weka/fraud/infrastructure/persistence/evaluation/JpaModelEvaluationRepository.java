package com.ai.ml.weka.fraud.infrastructure.persistence.evaluation;

import com.ai.ml.weka.fraud.application.port.out.IModelEvaluationRepository;
import com.ai.ml.weka.fraud.domain.model.paging.PageWindow;
import com.ai.ml.weka.fraud.domain.model.paging.PagedResult;
import com.ai.ml.weka.fraud.domain.model.training.ModelEvaluationSnapshot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaModelEvaluationRepository implements IModelEvaluationRepository {
    private static final String EVALUATED_AT_ATTRIBUTE = "evaluatedAt";
    private static final String ID_ATTRIBUTE = "id";
    private static final Sort NEWEST_FIRST =
        Sort.by(Sort.Direction.DESC, EVALUATED_AT_ATTRIBUTE, ID_ATTRIBUTE);

    private final IModelEvaluationEntityRepository modelEvaluationEntityRepository;

    public JpaModelEvaluationRepository(IModelEvaluationEntityRepository modelEvaluationEntityRepository) {
        this.modelEvaluationEntityRepository = modelEvaluationEntityRepository;
    }

    @Override
    public ModelEvaluationSnapshot save(ModelEvaluationSnapshot snapshot) {
        return this.modelEvaluationEntityRepository.save(ModelEvaluationEntity.fromDomain(snapshot))
            .toDomain();
    }

    @Override
    public Optional<ModelEvaluationSnapshot> findLatest() {
        return this.modelEvaluationEntityRepository.findFirstByOrderByEvaluatedAtDescIdDesc()
            .map(ModelEvaluationEntity::toDomain);
    }

    @Override
    public Optional<ModelEvaluationSnapshot> findById(Long id) {
        return this.modelEvaluationEntityRepository.findById(id)
            .map(ModelEvaluationEntity::toDomain);
    }

    @Override
    public PagedResult<ModelEvaluationSnapshot> findAll(PageWindow pageWindow) {
        Page<ModelEvaluationEntity> page = this.modelEvaluationEntityRepository.findAll(toPageable(pageWindow));

        return new PagedResult<>(
            page.map(ModelEvaluationEntity::toDomain).getContent(),
            pageWindow.page(),
            pageWindow.size(),
            page.getTotalElements());
    }

    private static PageRequest toPageable(PageWindow pageWindow) {
        return PageRequest.of(pageWindow.page() - 1, pageWindow.size(), NEWEST_FIRST);
    }
}
