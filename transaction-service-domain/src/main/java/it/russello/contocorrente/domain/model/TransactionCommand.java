package it.russello.contocorrente.domain.model;

import it.russello.contocorrente.domain.entity.TransactionType;

import java.math.BigDecimal;

public record TransactionCommand(
        BigDecimal amount,
        TransactionType type,
        Long destinationAccountId
) {
}