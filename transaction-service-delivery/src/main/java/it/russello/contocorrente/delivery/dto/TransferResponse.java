package it.russello.contocorrente.delivery.dto;

import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.model.TransactionResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferResponse(
        Long id,
        TransactionType type,
        BigDecimal amount,
        LocalDateTime occurredAt,
        BigDecimal balance,
        Long sourceAccountId,
        Long destinationAccountId,
        BigDecimal destinationBalance
) {

    public static TransferResponse from(TransactionResult result) {

        var transaction = result.transaction();

        return new TransferResponse(
                transaction.id(),
                transaction.type(),
                transaction.amount(),
                transaction.occurredAt(),
                result.balance(),
                transaction.sourceAccountId(),
                transaction.destinationAccountId(),
                result.destinationBalance()
        );
    }
}
