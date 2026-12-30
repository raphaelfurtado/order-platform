package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import java.time.Duration;

/** Time to wait before looking for pending events again. Used by a single thread. */
class PublishBackoff {

    private static final Duration NORMAL = Duration.ofMillis(500);
    private static final Duration FIRST_RETRY = Duration.ofSeconds(1);
    private static final Duration LIMIT = Duration.ofSeconds(30);

    private Duration delay = NORMAL;

    Duration delay() {
        return delay;
    }

    void succeeded() {
        delay = NORMAL;
    }

    void failed() {
        Duration next = delay.equals(NORMAL) ? FIRST_RETRY : delay.multipliedBy(2);
        delay = next.compareTo(LIMIT) > 0 ? LIMIT : next;
    }
}
