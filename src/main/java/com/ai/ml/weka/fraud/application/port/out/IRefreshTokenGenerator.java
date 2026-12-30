package com.ai.ml.weka.fraud.application.port.out;

/** Creates opaque refresh tokens and computes the hash under which they are stored. */
public interface IRefreshTokenGenerator {

    /** @return a new unpredictable token */
    String generate();

    /** @return the hash of a token; the same token always gives the same hash, so it can be searched */
    String hash(String token);
}
