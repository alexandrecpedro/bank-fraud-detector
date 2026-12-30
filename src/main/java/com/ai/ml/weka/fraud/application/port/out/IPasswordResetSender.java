package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.Email;

/** Delivers a password reset code to its owner. */
public interface IPasswordResetSender {

    /**
     * @param code the code itself, not its hash; implementations must not log or store it
     */
    void send(Email email, String code);
}
