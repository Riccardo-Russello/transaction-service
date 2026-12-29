package it.russello.contocorrente.domain.port.out;

import java.math.BigDecimal;
import java.util.Optional;

public interface AccountBalancePort {

    Optional<BigDecimal> findBalanceForUpdate(Long accountId);

    boolean existsById(Long accountId);
}