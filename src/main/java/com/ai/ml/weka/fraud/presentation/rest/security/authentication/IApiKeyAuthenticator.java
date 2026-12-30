package com.ai.ml.weka.fraud.presentation.rest.security.authentication;

import com.ai.ml.weka.fraud.domain.model.user.ERole;

import java.util.Optional;

public interface IApiKeyAuthenticator {
    /**
     * @return the role that owns the raw API key, or empty if the key is absent or unknown
     */
    Optional<ERole> authenticate(String rawKey);
}
