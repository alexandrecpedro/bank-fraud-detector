package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.PasswordResetCode;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Stores the password reset codes. Codes are only known by their hashes. */
public interface IPasswordResetCodeRepository {

    void save(PasswordResetCode code);

    Optional<PasswordResetCode> findByCodeHash(String codeHash);

    /**
     * Consumes a code, as a single atomic operation.
     *
     * @return false if it had already been used or discarded
     */
    boolean markUsed(UUID codeId, Instant now);

    void discardAllByUserId(UUID userId, Instant now);
}
