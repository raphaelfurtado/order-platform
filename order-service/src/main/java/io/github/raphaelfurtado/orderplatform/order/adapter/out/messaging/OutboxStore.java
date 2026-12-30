package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class OutboxStore {

    /** Any fixed number works, as long as nothing else in this database uses it. */
    private static final long PUBLISHER_LOCK = 3_001;

    private final JdbcClient jdbc;

    OutboxStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    record PendingEvent(long id, UUID eventId, UUID orderId, String payload) {
    }

    void add(UUID eventId, String eventType, UUID orderId, String payload) {
        jdbc.sql("""
                        INSERT INTO outbox (event_id, event_type, order_id, payload)
                        VALUES (:eventId, :eventType, :orderId, :payload)
                        """)
                .param("eventId", eventId)
                .param("eventType", eventType)
                .param("orderId", orderId)
                .param("payload", payload)
                .update();
    }

    /** Allows one publisher at a time, in any instance of the service, until the current transaction ends. */
    boolean tryLockForPublishing() {
        return jdbc.sql("SELECT pg_try_advisory_xact_lock(:lock)")
                .param("lock", PUBLISHER_LOCK)
                .query(Boolean.class)
                .single();
    }

    List<PendingEvent> findPending(int limit) {
        return jdbc.sql("""
                        SELECT id, event_id, order_id, payload FROM outbox
                        WHERE published_at IS NULL ORDER BY id LIMIT :limit
                        """)
                .param("limit", limit)
                .query(PendingEvent.class)
                .list();
    }

    long countPending() {
        return jdbc.sql("SELECT count(*) FROM outbox WHERE published_at IS NULL").query(Long.class).single();
    }

    void markPublished(long id, Instant publishedAt) {
        jdbc.sql("UPDATE outbox SET published_at = :publishedAt WHERE id = :id")
                .param("publishedAt", Timestamp.from(publishedAt))
                .param("id", id)
                .update();
    }

    int deletePublishedBefore(Instant limit) {
        return jdbc.sql("DELETE FROM outbox WHERE published_at < :limit")
                .param("limit", Timestamp.from(limit))
                .update();
    }
}
