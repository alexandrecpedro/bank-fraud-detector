package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.user.Password;

import java.util.UUID;

/** Lets an administrator set the password of a user who cannot recover it by email. */
public interface IPasswordAssignment {

    /**
     * Saves the new password of another user without email, and ends every session of that user.
     *
     * @param adminId  logged user, who must be an active administrator
     * @param username user that receives the password
     */
    void assignPassword(UUID adminId, String username, Password newPassword);
}
