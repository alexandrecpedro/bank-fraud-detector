package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.user.Password;

import java.util.UUID;

/** Lets a logged user replace the password. */
public interface IPasswordChange {

    /**
     * Checks the current password before saving the new one, and ends every session of the user.
     */
    void changePassword(UUID userId, String currentPassword, Password newPassword);
}
