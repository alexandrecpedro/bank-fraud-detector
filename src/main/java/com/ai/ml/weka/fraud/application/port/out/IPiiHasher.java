package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.Cpf;
import com.ai.ml.weka.fraud.domain.model.user.Email;

/** Keyed hashing of personal data. The same value always gives the same hash, so it can be searched. */
public interface IPiiHasher {

    String hash(Email email);

    String hash(Cpf cpf);
}
