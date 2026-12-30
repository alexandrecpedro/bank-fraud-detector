package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.Password;

public interface IPasswordReset {
    /**
     * Sends a reset code to the address when it belongs to an active user.
     * Completes the same way otherwise, so the caller cannot discover who is registered.
     */
    void requestReset(Email email);

    void resetPassword(String code, Password newPassword);
}
