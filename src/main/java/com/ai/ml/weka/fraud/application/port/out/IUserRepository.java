package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.ERole;

import java.util.Optional;
import java.util.UUID;

/** Stores the users of the API. Email and mobile are only known by their hashes. */
public interface IUserRepository {

    User save(User user);

    Optional<User> findById(UUID id);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmailHash(String emailHash);

    Optional<User> findByMobileHash(String mobileHash);

    boolean existsActiveByRole(ERole role);
}
