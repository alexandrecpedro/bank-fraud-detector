package com.ai.ml.weka.fraud.application.port.in;

import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.NewUser;

public interface IInitialAdminRegistration {

    /**
     * Registers the first administrator, who has no requester. Does nothing when an active
     * administrator already exists, so it is safe to call on every startup.
     *
     * @param newUser the data of the administrator
     * @throws RoleNotAllowedException if the user is not an administrator
     * @throws DuplicateUserException  if the username or a contact belongs to another user
     * @throws InvalidRequestException if the data is not valid
     */
    void registerInitialAdmin(NewUser newUser);
}
