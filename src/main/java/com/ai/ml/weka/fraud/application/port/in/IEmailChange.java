package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.user.Email;

import java.util.UUID;

/** Lets a logged user replace the email, or add one to a mobile-only account. */
public interface IEmailChange {

    /**
     * Checks the current password before saving the new email, which no other user may be using.
     */
    void changeEmail(UUID userId, String currentPassword, Email newEmail);
}
