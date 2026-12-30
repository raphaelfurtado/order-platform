package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.errors.TopicExistsException;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

/**
 * Creates the topic when Kafka becomes available. {@link KafkaAdmin} alone would only try once, during startup.
 */
@Component
class OrderEventsTopic {

    static final String NAME = "order.events";
    private static final int PARTITIONS = 3;
    /** Longer than the outbox keeps published events, so a consumer can be stopped for a while and lose nothing. */
    private static final Duration RETENTION = Duration.ofDays(30);
    private static final int TIMEOUT_SECONDS = 10;

    private final KafkaAdmin kafkaAdmin;
    private volatile boolean ready;

    OrderEventsTopic(KafkaAdmin kafkaAdmin) {
        this.kafkaAdmin = kafkaAdmin;
    }

    void ensureExists() {
        if (ready) {
            return;
        }
        // Without a replication factor, the broker uses its own default.
        var topic = new NewTopic(NAME, Optional.of(PARTITIONS), Optional.empty())
                .configs(Map.of(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(RETENTION.toMillis())));
        try (Admin admin = Admin.create(kafkaAdmin.getConfigurationProperties())) {
            admin.createTopics(List.of(topic)).all().get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KafkaException("Interrupted while creating the topic", e);
        } catch (ExecutionException e) {
            if (!(e.getCause() instanceof TopicExistsException)) {
                throw new KafkaException("Could not create the topic", e.getCause());
            }
        } catch (TimeoutException e) {
            throw new KafkaException("Could not create the topic", e);
        }
        ready = true;
    }

    /** Makes the next attempt check the topic again, because Kafka may have been recreated. */
    void checkAgain() {
        ready = false;
    }
}
