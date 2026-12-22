package it.russello.contocorrente.adapter.messaging;

import it.russello.contocorrente.adapter.messaging.SpringBalanceChangePublisher.BalanceChanged;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.kafka.publisher-enabled",
        havingValue = "true"
)
public class KafkaBalanceChangeListener {

    private final KafkaTemplate<String, String> kafka;

    @Value("${app.kafka.transaction-topic}")
    private String topic;

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void publish(BalanceChanged event) {

        String accountId = event.accountId().toString();

        kafka.send(
                topic,
                accountId,
                event.amount().toPlainString()
        ).join();
    }
}
