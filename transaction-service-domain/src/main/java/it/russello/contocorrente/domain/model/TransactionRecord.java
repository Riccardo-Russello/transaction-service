package it.russello.contocorrente.domain.model;

import it.russello.contocorrente.domain.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionRecord(
        Long id,
        TransactionType type,
        BigDecimal amount,
        LocalDateTime occurredAt,
        Long sourceAccountId,
        Long destinationAccountId
) {
}