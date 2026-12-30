package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging.OutboxStore.PendingEvent;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.common.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/** Sends pending events to Kafka, in the order they were stored. */
@Component
class OutboxPublisher {

    private static final int BATCH_SIZE = 100;
    /** Longer than max.block.ms plus delivery.timeout.ms, so Kafka gives up on the message before we do. */
    private static final int SEND_TIMEOUT_SECONDS = 20;

    private final OutboxStore store;
    private final OrderEventsTopic topic;
    private final KafkaTemplate<String, String> kafka;
    private final TransactionOperations transactions;
    private final Clock clock;

    OutboxPublisher(OutboxStore store, OrderEventsTopic topic, KafkaTemplate<String, String> kafka,
            TransactionOperations transactions, Clock clock) {
        this.store = store;
        this.topic = topic;
        this.kafka = kafka;
        this.transactions = transactions;
        this.clock = clock;
    }

    /**
     * Stops at the first failure, so that no event overtakes another. Events already sent stay marked.
     *
     * @return true when the batch was full, so there may be more events
     */
    boolean publishPending() {
        topic.ensureExists();
        Batch batch = transactions.execute(status -> publishBatch());
        if (batch.failure().isPresent()) {
            topic.checkAgain();
            throw batch.failure().get();
        }
        return batch.full();
    }

    private record Batch(boolean full, Optional<KafkaException> failure) {
    }

    private Batch publishBatch() {
        if (!store.tryLockForPublishing()) {
            return new Batch(false, Optional.empty());
        }
        List<PendingEvent> events = store.findPending(BATCH_SIZE);
        for (PendingEvent event : events) {
            try {
                send(event);
            } catch (KafkaException e) {
                return new Batch(false, Optional.of(e));
            }
            store.markPublished(event.id(), clock.instant());
        }
        return new Batch(events.size() == BATCH_SIZE, Optional.empty());
    }

    /** Returns only after Kafka confirms the message. */
    private void send(PendingEvent event) {
        try {
            kafka.send(OrderEventsTopic.NAME, event.orderId().toString(), event.payload())
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KafkaException("Interrupted while sending event " + event.eventId(), e);
        } catch (ExecutionException | TimeoutException | org.springframework.kafka.KafkaException e) {
            throw new KafkaException("Could not send event " + event.eventId(), e);
        }
    }
}
