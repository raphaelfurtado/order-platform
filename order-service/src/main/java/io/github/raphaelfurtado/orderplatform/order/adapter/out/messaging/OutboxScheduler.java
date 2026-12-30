package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/** Tests turn it off to publish events themselves. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "outbox.scheduling-enabled", matchIfMissing = true)
class OutboxScheduler implements SchedulingConfigurer {

    private static final Logger log = LoggerFactory.getLogger(OutboxScheduler.class);

    private final OutboxPublisher publisher;
    private final OutboxCleaner cleaner;
    private final OutboxStore store;
    private final PublishBackoff backoff = new PublishBackoff();

    OutboxScheduler(OutboxPublisher publisher, OutboxCleaner cleaner, OutboxStore store) {
        this.publisher = publisher;
        this.cleaner = cleaner;
        this.store = store;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        registrar.addTriggerTask(this::publish, context -> {
            Instant lastEnd = context.lastCompletion();
            return (lastEnd == null ? Instant.now() : lastEnd).plus(backoff.delay());
        });
        registrar.addFixedDelayTask(
                new IntervalTask(cleaner::deleteOldEvents, Duration.ofDays(1), Duration.ofMinutes(1)));
    }

    void publish() {
        try {
            boolean mayHaveMore;
            do {
                mayHaveMore = publisher.publishPending();
            } while (mayHaveMore);
            backoff.succeeded();
        } catch (RuntimeException e) {
            backoff.failed();
            log.warn("Could not publish events, pending={}, nextAttemptIn={}s, error={}, cause={}",
                    pendingCount(), backoff.delay().toSeconds(), e.getMessage(),
                    NestedExceptionUtils.getMostSpecificCause(e).toString());
        }
    }

    /** The failure may be in the database itself, and it still has to be logged. */
    private String pendingCount() {
        try {
            return String.valueOf(store.countPending());
        } catch (RuntimeException e) {
            return "unknown";
        }
    }
}
