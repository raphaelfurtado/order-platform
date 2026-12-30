package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.raphaelfurtado.orderplatform.order.IntegrationTest;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.kafka.KafkaContainer;

/** Runs with the publisher scheduled, as in production. */
@IntegrationTest
@Import(KafkaTestConfiguration.class)
@TestPropertySource(properties = {
        "spring.flyway.locations=classpath:db/migration,classpath:db/sample-data", "outbox.scheduling-enabled=true"})
@DirtiesContext // Stops the containers, to save memory.
@ExtendWith(OutputCaptureExtension.class)
class OutboxRecoveryIT {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private OutboxStore store;

    @Autowired
    private KafkaContainer kafka;

    @Test
    @DisplayName("003 CA-04: the event of a new order arrives within 5 seconds, only once")
    void shouldPublishNewOrder() throws Exception {
        await().atMost(Duration.ofSeconds(30)).until(() -> TopicReader.countPartitions(kafka) == 3);

        UUID orderId = OrderRequests.create(mvc);

        await().atMost(Duration.ofSeconds(5)).until(() -> publishedOrders().contains(orderId.toString()));
        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(4))
                .until(() -> publishedOrders().stream().filter(orderId.toString()::equals).count() == 1);
    }

    @Test
    @DisplayName("003 CA-09, CA-10 and CA-16: orders are accepted without Kafka and published when it returns")
    void shouldRecoverFromKafkaOutage(CapturedOutput output) throws Exception {
        await().atMost(Duration.ofSeconds(30)).until(() -> TopicReader.countPartitions(kafka) == 3);
        await().until(() -> store.countPending() == 0);
        List<String> orders;

        kafka.getDockerClient().pauseContainerCmd(kafka.getContainerId()).exec();
        try {
            String first = createWithinTwoSeconds();
            String second = createWithinTwoSeconds();
            await().atMost(Duration.ofSeconds(40)).until(() -> output.getAll().contains("pending=2"));
            orders = List.of(first, second, createWithinTwoSeconds());
            assertThat(store.countPending()).isEqualTo(3);
        } finally {
            kafka.getDockerClient().unpauseContainerCmd(kafka.getContainerId()).exec();
        }

        await().atMost(Duration.ofSeconds(60)).until(() -> store.countPending() == 0);
        assertThat(publishedOrders()).containsAll(orders);
        assertThat(output.getAll().lines().filter(line -> line.contains("pending=2")))
                .allMatch(line -> line.contains(" WARN "));
        assertThat(output).doesNotContain(OrderRequests.CUSTOMER);
    }

    private String createWithinTwoSeconds() throws Exception {
        long start = System.nanoTime();
        UUID orderId = OrderRequests.create(mvc);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
        return orderId.toString();
    }

    private List<String> publishedOrders() {
        return TopicReader.readAll(kafka).stream().map(message -> message.key()).toList();
    }
}
