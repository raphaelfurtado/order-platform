package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.testcontainers.kafka.KafkaContainer;

/** Reads every message that is in the topic now. */
final class TopicReader {

    private static final String TOPIC = "order.events";

    private TopicReader() {
    }

    static List<ConsumerRecord<String, String>> readAll(KafkaContainer kafka) {
        try (var consumer = consumer(kafka)) {
            List<TopicPartition> partitions = partitions(consumer);
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            Map<TopicPartition, Long> end = consumer.endOffsets(partitions);

            List<ConsumerRecord<String, String>> records = new ArrayList<>();
            while (partitions.stream().anyMatch(partition -> consumer.position(partition) < end.get(partition))) {
                consumer.poll(Duration.ofMillis(100)).forEach(records::add);
            }
            return records;
        }
    }

    static int countPartitions(KafkaContainer kafka) {
        try (var consumer = consumer(kafka)) {
            return partitions(consumer).size();
        }
    }

    static Duration retention(KafkaContainer kafka) {
        var topic = new ConfigResource(ConfigResource.Type.TOPIC, TOPIC);
        try (var admin = Admin.create(
                Map.<String, Object>of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()))) {
            String millis = admin.describeConfigs(List.of(topic)).all().toCompletionStage().toCompletableFuture()
                    .join().get(topic).get(TopicConfig.RETENTION_MS_CONFIG).value();
            return Duration.ofMillis(Long.parseLong(millis));
        }
    }

    private static KafkaConsumer<String, String> consumer(KafkaContainer kafka) {
        return new KafkaConsumer<>(
                Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                        ConsumerConfig.ALLOW_AUTO_CREATE_TOPICS_CONFIG, false),
                new StringDeserializer(), new StringDeserializer());
    }

    private static List<TopicPartition> partitions(KafkaConsumer<String, String> consumer) {
        List<PartitionInfo> partitions = consumer.partitionsFor(TOPIC);
        return partitions == null ? List.of()
                : partitions.stream().map(info -> new TopicPartition(TOPIC, info.partition())).toList();
    }
}
