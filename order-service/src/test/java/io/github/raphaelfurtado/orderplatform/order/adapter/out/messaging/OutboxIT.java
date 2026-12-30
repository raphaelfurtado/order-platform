package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.raphaelfurtado.orderplatform.order.IntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@IntegrationTest
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/sample-data")
class OutboxIT {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private OutboxStore store;

    @BeforeEach
    void cleanTables() {
        jdbc.sql("TRUNCATE outbox, idempotency_keys, order_items, orders").update();
    }

    @Test
    @DisplayName("003 CA-06: a rejected order generates no event")
    void shouldNotStoreEventOfRejectedOrder() {
        assertThat(OrderRequests.post(mvc, "key-1", UUID.randomUUID().toString())).hasStatus(400);

        assertThat(count("outbox")).isZero();
    }

    @Test
    @DisplayName("003 CA-07: the order isn't stored when its event can't be")
    void shouldRollBackOrderWhenEventFails() {
        jdbc.sql("ALTER TABLE outbox RENAME TO outbox_unavailable").update();
        try {
            assertThat(OrderRequests.post(mvc, "key-1", OrderRequests.MOUSE)).hasStatus(500);
        } finally {
            jdbc.sql("ALTER TABLE outbox_unavailable RENAME TO outbox").update();
        }

        assertThat(count("orders")).isZero();
        assertThat(count("outbox")).isZero();
    }

    @Test
    @DisplayName("003 CA-08: a repeated request generates a single event")
    void shouldStoreOneEventForRepeatedRequest() {
        assertThat(OrderRequests.post(mvc, "key-1", OrderRequests.MOUSE)).hasStatus(201);
        assertThat(OrderRequests.post(mvc, "key-1", OrderRequests.MOUSE)).hasStatus(201);

        assertThat(count("outbox")).isEqualTo(1);
    }

    @Test
    @DisplayName("003 CA-17: only events published more than 7 days ago are deleted")
    void shouldDeleteOnlyOldPublishedEvents() {
        Instant now = Instant.parse("2026-12-30T10:00:00Z");
        UUID old = addEvent(now.minus(Duration.ofDays(8)));
        UUID recent = addEvent(now.minus(Duration.ofDays(6)));
        UUID pending = addEvent(null);

        new OutboxCleaner(store, Clock.fixed(now, ZoneOffset.UTC)).deleteOldEvents();

        assertThat(jdbc.sql("SELECT event_id FROM outbox").query(UUID.class).list())
                .containsExactlyInAnyOrder(recent, pending).doesNotContain(old);
    }

    private UUID addEvent(Instant publishedAt) {
        UUID eventId = UUID.randomUUID();
        store.add(eventId, "OrderCreated", UUID.randomUUID(), "{}");
        if (publishedAt != null) {
            store.markPublished(jdbc.sql("SELECT max(id) FROM outbox").query(Long.class).single(), publishedAt);
        }
        return eventId;
    }

    private long count(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table).query(Long.class).single();
    }
}
