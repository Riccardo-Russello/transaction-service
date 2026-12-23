package it.russello.contocorrente.adapter.messaging;

import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class KafkaBalanceChangePublisher implements BalanceChangePublisher {

    private final ApplicationEventPublisher events;
    private final KafkaTemplate<String, String> kafka;

    @Value("${app.kafka.transaction-topic}")
    private String topic;

    @Value("${app.kafka.publisher-enabled:false}")
    private boolean enabled;

    public record BalanceChange(Long accountId, BigDecimal amount) {
    }

    @Override
    public void publish(Long accountId, BigDecimal amount) {
        events.publishEvent(new BalanceChange(accountId, amount));
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void sendKafka(BalanceChange event) {
        if (!enabled) {
            return;
        }

        kafka.send(
                topic,
                event.accountId().toString(),
                event.amount().toPlainString()
        ).join();
    }
}
