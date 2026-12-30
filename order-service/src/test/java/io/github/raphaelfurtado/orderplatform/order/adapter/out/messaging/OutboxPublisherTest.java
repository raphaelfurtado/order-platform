package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging.OutboxStore.PendingEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.LongStream;
import org.apache.kafka.common.KafkaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class OutboxPublisherTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    private final OutboxStore store = mock();
    private final KafkaTemplate<String, String> kafka = mock();
    private final PlatformTransactionManager transactionManager = mock();
    private final OutboxPublisher publisher = new OutboxPublisher(
            store, mock(), kafka, new TransactionTemplate(transactionManager), Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        when(store.tryLockForPublishing()).thenReturn(true);
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void shouldStopAtTheEventThatFailedAndKeepTheOthersMarked() {
        List<PendingEvent> events = pendingEvents(3);
        when(kafka.send(anyString(), anyString(), eq("payload-2")))
                .thenReturn(CompletableFuture.failedFuture(new KafkaException("refused")));

        assertThatThrownBy(publisher::publishPending)
                .isInstanceOf(KafkaException.class)
                .hasMessageContaining(events.get(1).eventId().toString());

        verify(store).markPublished(1, NOW);
        verify(store, times(1)).markPublished(anyLong(), any());
        verify(kafka, never()).send(anyString(), anyString(), eq("payload-3"));
        verify(transactionManager).commit(any());
        verify(transactionManager, never()).rollback(any());
    }

    @Test
    void shouldSayThereMayBeMoreEventsWhenTheBatchIsFull() {
        pendingEvents(100);

        assertThat(publisher.publishPending()).isTrue();

        verify(store, times(100)).markPublished(anyLong(), any());
    }

    @Test
    void shouldSayThereAreNoMoreEventsWhenTheBatchIsNotFull() {
        pendingEvents(99);

        assertThat(publisher.publishPending()).isFalse();
    }

    private List<PendingEvent> pendingEvents(int count) {
        List<PendingEvent> events = LongStream.rangeClosed(1, count)
                .mapToObj(id -> new PendingEvent(id, UUID.randomUUID(), UUID.randomUUID(), "payload-" + id))
                .toList();
        when(store.findPending(anyInt())).thenReturn(events);
        return events;
    }
}
