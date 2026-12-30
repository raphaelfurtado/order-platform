package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PublishBackoffTest {

    private final PublishBackoff backoff = new PublishBackoff();

    @Test
    @DisplayName("003 CA-26: the delay grows up to 30 seconds and returns to normal after a success")
    void shouldGrowUntilTheLimitAndReset() {
        Duration normal = backoff.delay();
        List<Long> delays = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            backoff.failed();
            delays.add(backoff.delay().toSeconds());
        }

        assertThat(delays).containsExactly(1L, 2L, 4L, 8L, 16L, 30L, 30L, 30L);

        backoff.succeeded();
        assertThat(backoff.delay()).isEqualTo(normal).isPositive().isLessThanOrEqualTo(Duration.ofSeconds(1));
    }
}
