package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
class OutboxCleaner {

    private static final Duration RETENTION = Duration.ofDays(7);

    private final OutboxStore store;
    private final Clock clock;

    OutboxCleaner(OutboxStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    /** Pending events are never deleted, whatever their age. */
    void deleteOldEvents() {
        store.deletePublishedBefore(clock.instant().minus(RETENTION));
    }
}
