package com.ai.ml.weka.fraud.application.port.out;

import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.Mobile;

/** Keyed hashing of personal data. The same value always gives the same hash, so it can be searched. */
public interface IPiiHasher {

    String hash(Email email);

    String hash(Mobile mobile);
}
