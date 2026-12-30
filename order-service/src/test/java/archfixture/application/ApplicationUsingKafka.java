package archfixture.application;

import org.springframework.kafka.core.KafkaTemplate;

/** Breaks the rule on purpose, to prove that the architecture test detects it. */
public class ApplicationUsingKafka {

    private KafkaTemplate<String, String> kafka;
}
