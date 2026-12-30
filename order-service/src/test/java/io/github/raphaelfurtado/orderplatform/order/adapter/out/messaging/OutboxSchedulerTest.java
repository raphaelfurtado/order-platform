package io.github.raphaelfurtado.orderplatform.order.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;

@ExtendWith(OutputCaptureExtension.class)
class OutboxSchedulerTest {

    private final OutboxPublisher publisher = mock();
    private final OutboxStore store = mock();
    private final OutboxScheduler scheduler = new OutboxScheduler(publisher, mock(), store);

    @Test
    void shouldWarnEvenWhenPendingEventsCannotBeCounted(CapturedOutput output) {
        when(publisher.publishPending()).thenThrow(new DataAccessResourceFailureException("database is down"));
        when(store.countPending()).thenThrow(new DataAccessResourceFailureException("database is down"));

        scheduler.publish();

        assertThat(output).contains("WARN", "pending=unknown", "nextAttemptIn=1s", "database is down");
    }

    @Test
    void shouldSayWhichEventFailedAndWhy(CapturedOutput output) {
        when(publisher.publishPending()).thenThrow(
                new KafkaException("Could not send event 42", new RecordTooLargeException("too large")));

        scheduler.publish();

        assertThat(output).contains("Could not send event 42", "RecordTooLargeException: too large");
    }
}
