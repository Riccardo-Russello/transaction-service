package it.russello.contocorrente.service;

import it.russello.contocorrente.adapter.messaging.KafkaBalanceChangePublisher;
import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import it.russello.contocorrente.adapter.messaging.KafkaBalanceChangePublisher.BalanceChange;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class KafkaBalanceChangePublisherTest {
    @Test
    void propagatesKafkaSendFailure() {
        KafkaTemplate<String, String> kafka = mock();
        var publisher = new KafkaBalanceChangePublisher(mock(), kafka);
        String topic = "account-balance-changed";
        ReflectionTestUtils.setField(publisher, "topic", topic);
        ReflectionTestUtils.setField(publisher, "enabled", true);

        var cause = new TimeoutException("Kafka non raggiungibile");
        when(kafka.send(topic, "1", "-12.34"))
                .thenReturn(CompletableFuture.failedFuture(cause));

        var event = new BalanceChange(1L, new BigDecimal("-12.34"));

        var failure = assertThrows(
                CompletionException.class,
                () -> publisher.sendKafka(event)
        );
        assertSame(cause, failure.getCause());
    }
}
