package it.russello.contocorrente.adapter.messaging;

import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class SpringBalanceChangePublisher
        implements BalanceChangePublisher {

    private final ApplicationEventPublisher events;

    public record BalanceChanged(Long accountId, BigDecimal amount) {
    }

    @Override
    public void publish(Long accountId, BigDecimal amount) {
        events.publishEvent(new BalanceChanged(accountId, amount));
    }
}
