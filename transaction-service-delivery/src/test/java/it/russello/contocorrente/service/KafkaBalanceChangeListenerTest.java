package it.russello.contocorrente.service;

import it.russello.contocorrente.adapter.messaging.KafkaBalanceChangeListener;
import it.russello.contocorrente.adapter.messaging.SpringBalanceChangePublisher.BalanceChanged;
import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class KafkaBalanceChangeListenerTest {
    @Test
    void propagatesKafkaSendFailure() {
        KafkaTemplate<String, String> kafka = mock();
        var publisher = new KafkaBalanceChangeListener(kafka);
        String topic = "account-blanace-changed";
        ReflectionTestUtils.setField(publisher, "topic", topic);

        var cause = new TimeoutException("Kafka non raggiungibile");
        when(kafka.send(topic, "1", "-12.34"))
                .thenReturn(CompletableFuture.failedFuture(cause));

        var event = new BalanceChanged(1L, new BigDecimal("-12.34"));

        var failure = assertThrows(CompletionException.class, () -> publisher.publish(event));
        assertSame(cause, failure.getCause());
    }
}
