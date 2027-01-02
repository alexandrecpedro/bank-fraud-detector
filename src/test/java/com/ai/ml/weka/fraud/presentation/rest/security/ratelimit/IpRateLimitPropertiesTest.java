package com.ai.ml.weka.fraud.presentation.rest.security.ratelimit;

import com.ai.ml.weka.fraud.domain.model.throttling.RateLimit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

public class IpRateLimitPropertiesTest {
    private static final String PREFIX = "fraud.security.ip-rate-limit";
    private static final RateLimit LIMIT = new RateLimit(10, Duration.ofMinutes(1));

    @Test
    void bindsTheLimitOfEveryPolicy() {
        Map<String, String> source = Stream.of(EIpRateLimitPolicy.values())
            .map(policy -> PREFIX + ".policies." + policy.name().toLowerCase())
            .flatMap(key -> Stream.of(
                Map.entry(key + ".max-attempts", "10"),
                Map.entry(key + ".window", "1m")))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        IpRateLimitProperties properties = new Binder(new MapConfigurationPropertySource(source))
            .bind(PREFIX, IpRateLimitProperties.class)
            .get();

        assertThat(EIpRateLimitPolicy.values())
            .allSatisfy(policy -> assertThat(properties.limitOf(policy)).isEqualTo(LIMIT));
    }

    @Test
    void rejectsAMissingPolicy() {
        Map<EIpRateLimitPolicy, RateLimit> policies = Map.of(EIpRateLimitPolicy.LOGIN, LIMIT);

        assertThatIllegalArgumentException().isThrownBy(() -> new IpRateLimitProperties(policies));
    }

    @Test
    void rejectsNoPolicies() {
        assertThatNullPointerException().isThrownBy(() -> new IpRateLimitProperties(null));
    }

    @Test
    void isNotAffectedByLaterChangesToTheSource() {
        Map<EIpRateLimitPolicy, RateLimit> policies = new EnumMap<>(EIpRateLimitPolicy.class);
        Stream.of(EIpRateLimitPolicy.values()).forEach(policy -> policies.put(policy, LIMIT));
        IpRateLimitProperties properties = new IpRateLimitProperties(policies);

        policies.clear();

        assertThat(properties.limitOf(EIpRateLimitPolicy.DEFAULT)).isEqualTo(LIMIT);
    }
}
