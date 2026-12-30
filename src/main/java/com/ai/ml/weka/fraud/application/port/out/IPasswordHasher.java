package com.ai.ml.weka.fraud.application.port.out;

/** One-way, salted and slow hashing of passwords. */
public interface IPasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
