package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.application.port.out.IPiiHasher;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import com.ai.ml.weka.fraud.domain.model.user.Mobile;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

/** HMAC-SHA256 with a key kept outside the database, so a leaked table cannot be reversed by guessing values. */
@Component
public class HmacPiiHasher implements IPiiHasher {

    private final ISecretKeyStore keys;

    public HmacPiiHasher(ISecretKeyStore keys) {
        this.keys = keys;
    }

    @Override
    public String hash(Email email) {
        return hmac(email.value());
    }

    @Override
    public String hash(Mobile mobile) {
        return hmac(mobile.value());
    }

    private String hmac(String value) {
        try {
            // Mac is not thread-safe, so each call uses its own.
            Mac mac = Mac.getInstance(keys.key(ESecretKey.PII_HASHING).getAlgorithm());
            mac.init(keys.key(ESecretKey.PII_HASHING));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not hash personal data", exception);
        }
    }
}
