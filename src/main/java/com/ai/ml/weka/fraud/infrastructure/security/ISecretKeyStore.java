package com.ai.ml.weka.fraud.infrastructure.security;

import javax.crypto.SecretKey;

/** Gives the application's secret keys, creating each one the first time it is needed. */
public interface ISecretKeyStore {
    SecretKey key(ESecretKey secretKey);
}
