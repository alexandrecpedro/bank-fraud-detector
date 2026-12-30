package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;

import java.util.UUID;
import java.util.function.UnaryOperator;

/** Stores the failed logins of each user. */
public interface ILoginAttemptsRepository {

    /** @return {@link LoginAttempts#none()} for a user without failed logins */
    LoginAttempts findByUserId(UUID userId);

    /**
     * Applies a change to the attempts of a user as a single atomic operation,
     * so that concurrent failed logins are all counted.
     */
    void update(UUID userId, UnaryOperator<LoginAttempts> change);
}
