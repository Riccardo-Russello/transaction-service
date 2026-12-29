package it.russello.contocorrente.domain.model;

import java.math.BigDecimal;

public record TransactionResult(
        TransactionRecord transaction,
        BigDecimal balance,
        BigDecimal destinationBalance
) {
}
