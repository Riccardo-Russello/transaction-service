package it.russello.contocorrente.delivery.dto;

import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.model.TransactionRecord;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionListResponse(
        Long id,
        TransactionType type,
        BigDecimal amount,
        LocalDateTime occurredAt,
        Long sourceAccountId,
        Long destinationAccountId
) {

    public static TransactionListResponse from(
            TransactionRecord transaction) {

        return new TransactionListResponse(
                transaction.id(),
                transaction.type(),
                transaction.amount(),
                transaction.occurredAt(),
                transaction.sourceAccountId(),
                transaction.destinationAccountId()
        );
    }
}
