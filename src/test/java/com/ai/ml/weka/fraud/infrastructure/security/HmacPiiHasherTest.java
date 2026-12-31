package com.ai.ml.weka.fraud.infrastructure.security;

import com.ai.ml.weka.fraud.domain.model.user.Cpf;
import com.ai.ml.weka.fraud.domain.model.user.Email;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;

import static org.assertj.core.api.Assertions.assertThat;

public class HmacPiiHasherTest {
    private static final Email EMAIL = new Email("jane@example.com");
    private static final Cpf CPF = new Cpf("52998224725");

    private final HmacPiiHasher hasher = hasherWithANewKey();

    private static HmacPiiHasher hasherWithANewKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
        return new HmacPiiHasher(purpose -> key);
    }

    @Test
    void producesAHashThatFitsTheColumnAndHidesTheValue() {
        assertThat(hasher.hash(EMAIL)).matches("[0-9a-f]{64}");
        assertThat(hasher.hash(CPF)).matches("[0-9a-f]{64}").doesNotContain(CPF.value());
    }

    @Test
    void givesTheSameHashForTheSameValue() {
        assertThat(hasher.hash(new Email(" Jane@Example.com "))).isEqualTo(hasher.hash(EMAIL));
        assertThat(hasher.hash(new Cpf("529.982.247-25"))).isEqualTo(hasher.hash(CPF));
    }

    @Test
    void givesDifferentHashesForDifferentValues() {
        assertThat(hasher.hash(new Email("john@example.com"))).isNotEqualTo(hasher.hash(EMAIL));
    }

    @Test
    void dependsOnTheKey() {
        assertThat(hasherWithANewKey().hash(CPF)).isNotEqualTo(hasher.hash(CPF));
    }
}
