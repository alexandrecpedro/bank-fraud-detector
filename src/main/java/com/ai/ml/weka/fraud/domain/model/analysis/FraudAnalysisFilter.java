package com.ai.ml.weka.fraud.domain.model.analysis;

import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.model.EOrigin;

import java.time.Instant;

/** Optional criteria to search analyses; a null field is not filtered. */
public record FraudAnalysisFilter(
    EOrigin origin,
    Boolean isFraud,
    Double minAmount,
    Double maxAmount,
    Instant from,
    Instant to
) {
    public FraudAnalysisFilter {
        if (minAmount != null && maxAmount != null && minAmount > maxAmount) {
            throw new InvalidRequestException(EErrorMessage.INVALID_AMOUNT_RANGE.message());
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException(EErrorMessage.INVALID_DATE_RANGE.message());
        }
    }
}
