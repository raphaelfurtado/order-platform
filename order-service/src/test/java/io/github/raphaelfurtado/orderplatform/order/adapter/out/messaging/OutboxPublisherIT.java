package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;

import io.github.raphaelfurtado.orderplatform.order.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.kafka.KafkaContainer;

@IntegrationTest
@Import(KafkaTestConfiguration.class)
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/sample-data")
@DirtiesContext // Stops the containers, to save memory.
class OutboxPublisherIT {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private OutboxStore store;

    @Autowired
    private OutboxPublisher publisher;

    @Autowired
    private KafkaContainer kafka;

    @BeforeEach
    void cleanTables() {
        jdbc.sql("TRUNCATE outbox, idempotency_keys, order_items, orders").update();
    }

    @Test
    @DisplayName("003 CA-05: the message follows the contract and its key is the order ID")
    void shouldPublishTheContract() throws Exception {
        UUID orderId = OrderRequests.create(mvc);
        String createdAt = jdbc.sql("SELECT created_at FROM orders").query(java.time.OffsetDateTime.class)
                .single().toInstant().toString();

        publisher.publishPending();

        List<ConsumerRecord<String, String>> messages = messagesOf(orderId);
        assertThat(messages).hasSize(1);
        Map<String, Object> message = JsonPath.read(messages.getFirst().value(), "$");
        assertThat(message).containsOnlyKeys(
                "eventId", "eventType", "eventVersion", "occurredAt", "orderId", "items");
        assertThat(message).containsEntry("eventType", "OrderCreated").containsEntry("eventVersion", 1)
                .containsEntry("orderId", orderId.toString()).containsEntry("occurredAt", createdAt)
                .containsEntry("items", List.of(
                        Map.of("productId", OrderRequests.MOUSE, "quantity", 2),
                        Map.of("productId", OrderRequests.CABLE, "quantity", 1)));
        assertThat(store.countPending()).isZero();
    }

    @Test
    @DisplayName("003 CA-12: the topic is created with 3 partitions")
    void shouldCreateTopic() {
        publisher.publishPending();

        assertThat(TopicReader.countPartitions(kafka)).isEqualTo(3);
    }

    @Test
    @DisplayName("003 CA-27: the topic keeps events for 30 days")
    void shouldKeepEventsFor30Days() {
        publisher.publishPending();

        assertThat(TopicReader.retention(kafka)).isEqualTo(Duration.ofDays(30));
    }

    @Test
    @DisplayName("003 CA-13: an event sent but not marked is sent again with the same ID")
    void shouldRepeatEventThatWasNotMarked() {
        UUID orderId = UUID.randomUUID();
        UUID eventId = addEvent(orderId);
        jdbc.sql("""
                CREATE FUNCTION reject_update() RETURNS trigger LANGUAGE plpgsql
                AS 'BEGIN RAISE EXCEPTION ''simulated failure''; END'
                """).update();
        jdbc.sql("CREATE TRIGGER reject_update BEFORE UPDATE ON outbox EXECUTE FUNCTION reject_update()").update();
        try {
            assertThatException().isThrownBy(publisher::publishPending).withMessageContaining("simulated failure");
        } finally {
            jdbc.sql("DROP FUNCTION reject_update CASCADE").update();
        }

        publisher.publishPending();

        assertThat(messagesOf(orderId)).extracting(ConsumerRecord::value)
                .containsExactly(payload(eventId), payload(eventId));
    }

    @Test
    @DisplayName("003 CA-14: two simultaneous publishers don't repeat events")
    void shouldNotRepeatEventsWithTwoPublishers() throws Exception {
        UUID orderId = UUID.randomUUID();
        List<String> events = addEvents(orderId, 50);

        publishTwiceAtTheSameTime();

        assertThat(messagesOf(orderId)).extracting(ConsumerRecord::value).containsExactlyInAnyOrderElementsOf(events);
    }

    @Test
    @DisplayName("003 CA-15: two simultaneous publishers keep the order of the events of an order")
    void shouldKeepOrderWithTwoPublishers() throws Exception {
        UUID orderId = UUID.randomUUID();
        List<String> events = addEvents(orderId, 3);

        publishTwiceAtTheSameTime();

        assertThat(messagesOf(orderId)).extracting(ConsumerRecord::value).containsExactlyElementsOf(events);
    }

    @Test
    @DisplayName("003 CA-21: the documented example has the fields of a real event")
    void shouldMatchDocumentedExample() throws Exception {
        String document = Files.readString(Path.of("../.docs/events.md"));
        String example = document.substring(document.indexOf("```json") + 7);
        example = example.substring(0, example.indexOf("```"));
        UUID orderId = OrderRequests.create(mvc);

        publisher.publishPending();

        String message = messagesOf(orderId).getFirst().value();
        for (String path : List.of("$", "$.items[0]")) {
            assertThat(JsonPath.<Map<String, Object>>read(example, path).keySet())
                    .isEqualTo(JsonPath.<Map<String, Object>>read(message, path).keySet());
        }
    }

    private void publishTwiceAtTheSameTime() throws Exception {
        var start = new CyclicBarrier(2);
        Callable<Boolean> publish = () -> {
            start.await();
            return publisher.publishPending();
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (var result : executor.invokeAll(List.of(publish, publish))) {
                result.get();
            }
        }
    }

    private List<ConsumerRecord<String, String>> messagesOf(UUID orderId) {
        return TopicReader.readAll(kafka).stream().filter(m -> orderId.toString().equals(m.key())).toList();
    }

    private List<String> addEvents(UUID orderId, int count) {
        Stream<UUID> ids = IntStream.range(0, count).mapToObj(i -> addEvent(orderId));
        return ids.map(OutboxPublisherIT::payload).toList();
    }

    private UUID addEvent(UUID orderId) {
        UUID eventId = UUID.randomUUID();
        store.add(eventId, "OrderCreated", orderId, payload(eventId));
        return eventId;
    }

    private static String payload(UUID eventId) {
        return "{\"eventId\":\"" + eventId + "\"}";
    }
}
