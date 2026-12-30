package com.ai.ml.weka.fraud.application.port.out;

/** Creates opaque secrets, such as refresh tokens and reset codes, and the hash under which they are stored. */
public interface ISecretGenerator {

    /** @return a new unpredictable secret */
    String generate();

    /** @return the hash of a secret; the same secret always gives the same hash, so it can be searched */
    String hash(String secret);
}
