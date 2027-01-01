package com.ai.ml.weka.fraud.application.service.credential;

import com.ai.ml.weka.fraud.domain.model.user.Password;
import com.ai.ml.weka.fraud.domain.model.user.User;

public interface IPasswordReplacer {
    /**
     * Stores the hash of the new password, clears the failed attempts and ends every session of the user.
     * The caller must have already checked that the password may be replaced.
     */
    void replace(User user, Password newPassword);
}
