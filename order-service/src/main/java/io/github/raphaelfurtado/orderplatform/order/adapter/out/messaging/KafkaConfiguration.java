package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.ProducerListener;

@Configuration(proxyBeanMethods = false)
class KafkaConfiguration {

    /** Replaces the default listener, which logs an error for each message. OutboxScheduler logs failures. */
    @Bean
    ProducerListener<Object, Object> producerListener() {
        return new ProducerListener<>() {
        };
    }
}
