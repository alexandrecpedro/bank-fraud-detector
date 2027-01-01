package com.ai.ml.weka.fraud.application.service.credential;

import com.ai.ml.weka.fraud.domain.model.user.User;

import java.util.UUID;

/**
 * Confirms that whoever asks for a sensitive change knows the current password.
 */
public interface ICurrentPasswordVerifier {

    /**
     * Returns the active and unlocked user when the current password matches.
     * A wrong password counts as a failure towards the account lock.
     *
     * @throws com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException
     *         for an unknown, inactive or locked user, or a wrong password
     */
    User verify(UUID userId, String currentPassword);
}
