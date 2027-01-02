package com.ai.ml.weka.fraud.domain.model.throttling;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class RateWindowTest {
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final RateLimit LIMIT = new RateLimit(2, Duration.ofMinutes(1));

    @Test
    void acceptsAttemptsUpToTheLimit() {
        RateWindow first = RateWindow.openedAt(NOW);
        RateWindow second = first.register(NOW.plusSeconds(1), LIMIT);

        assertThat(first.isWithin(LIMIT)).isTrue();
        assertThat(second.isWithin(LIMIT)).isTrue();
        assertThat(second.register(NOW.plusSeconds(2), LIMIT).isWithin(LIMIT)).isFalse();
    }

    @Test
    void stopsCountingRightAboveTheLimit() {
        RateWindow exceeded = new RateWindow(NOW, 3);

        assertThat(exceeded.register(NOW.plusSeconds(1), LIMIT)).isEqualTo(exceeded);
    }

    @Test
    void opensANewWindowWhenThePreviousOneExpires() {
        Instant end = NOW.plus(LIMIT.window());
        RateWindow exceeded = new RateWindow(NOW, 3);

        assertThat(exceeded.isExpired(end.minusMillis(1), LIMIT)).isFalse();
        assertThat(exceeded.isExpired(end, LIMIT)).isTrue();
        assertThat(exceeded.register(end, LIMIT)).isEqualTo(RateWindow.openedAt(end));
    }

    @Test
    void tellsHowLongUntilTheWindowCloses() {
        RateWindow window = RateWindow.openedAt(NOW);

        assertThat(window.remaining(NOW.plusSeconds(20), LIMIT)).isEqualTo(Duration.ofSeconds(40));
        assertThat(window.remaining(NOW.plus(LIMIT.window()), LIMIT)).isZero();
        assertThat(window.remaining(NOW.plus(LIMIT.window()).plusSeconds(1), LIMIT)).isZero();
    }

    @Test
    void rejectsAnInvalidWindow() {
        assertThatThrownBy(() -> new RateWindow(null, 1)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RateWindow(NOW, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAnInvalidLimit() {
        Duration window = Duration.ofMinutes(1);
        Duration negative = window.negated();

        assertThatThrownBy(() -> new RateLimit(0, window)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimit(1, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimit(1, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimit(1, negative)).isInstanceOf(IllegalArgumentException.class);
    }
}
