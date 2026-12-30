package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.ERole;

import java.util.Optional;
import java.util.UUID;

/** Stores the users of the API. Email and CPF are only known by their hashes. */
public interface IUserRepository {

    ApiUser save(ApiUser user);

    Optional<ApiUser> findById(UUID id);

    Optional<ApiUser> findByEmailHash(String emailHash);

    Optional<ApiUser> findByCpfHash(String cpfHash);

    boolean existsActiveByRole(ERole role);
}
