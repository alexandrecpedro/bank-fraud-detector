package com.ai.ml.weka.fraud.infrastructure.security;

import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class RandomSecretGeneratorTest {
    private final RandomSecretGenerator generator = new RandomSecretGenerator();

    @Test
    void generates256BitUrlSafeSecrets() {
        String secret = generator.generate();

        assertThat(secret).matches("[A-Za-z0-9_-]{43}");
        assertThat(Base64.getUrlDecoder().decode(secret)).hasSize(32);
    }

    @Test
    void neverRepeatsASecret() {
        assertThat(Stream.generate(generator::generate).limit(100)).doesNotHaveDuplicates();
    }

    @Test
    void givesTheSameHashForTheSameSecret() {
        String secret = generator.generate();

        assertThat(generator.hash(secret))
            .matches("[0-9a-f]{64}")
            .isEqualTo(new RandomSecretGenerator().hash(secret));
    }

    @Test
    void givesDifferentHashesForDifferentSecrets() {
        assertThat(generator.hash(generator.generate())).isNotEqualTo(generator.hash(generator.generate()));
    }
}
