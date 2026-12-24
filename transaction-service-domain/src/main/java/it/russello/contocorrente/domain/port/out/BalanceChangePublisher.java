package it.russello.contocorrente.domain.port.out;

import java.math.BigDecimal;

public interface BalanceChangePublisher {

    void publish(Long accountId, BigDecimal amount);
}
