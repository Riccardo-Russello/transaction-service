package it.russello.contocorrente.domain.validation;

import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.exception.TransactionException;
import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.port.out.AccountBalancePort;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

@RequiredArgsConstructor
public class TransactionValidator {

    private static final BigDecimal MAX_MONEY =
            new BigDecimal("9999999999999.99");

    private final AccountBalancePort accounts;

    public void validateAccountId(Long accountId) {
        if (accountId == null || accountId <= 0) {
            throw invalidTransaction("Id del conto deve essere positivo");
        }
    }

    public void validateTransaction(
            Long accountId,
            TransactionCommand command) {

        validateAccountId(accountId);

        if (command == null || command.type() == null
                || command.amount() == null
                || command.amount().signum() <= 0
                || command.amount().scale() > 2
                || command.amount().compareTo(MAX_MONEY) > 0) {
            throw invalidTransaction("Dati del movimento non validi");
        }

        if (command.type() == TransactionType.TRANSFER) {
            validateTransfer(accountId, command.destinationAccountId());
        } else if (command.destinationAccountId() != null) {
            throw invalidTransaction("Destinatario non ammesso");
        }
    }

    private void validateTransfer(Long sourceId, Long destinationId) {
        if (destinationId == null || destinationId <= 0) {
            throw invalidTransaction(
                    "Id dei conti devono essere positivi"
            );
        }

        if (sourceId.equals(destinationId)) {
            throw invalidTransaction(
                    "Id dei conti sorgente e destinazione devono essere diversi"
            );
        }
    }

    public void validateSufficientBalance(
            BigDecimal balance,
            BigDecimal amount) {

        if (balance.compareTo(amount) < 0) {
            throw new TransactionException(
                    "INSUFFICIENT_BALANCE",
                    "Saldo insufficiente"
            );
        }
    }

    public void validateBalanceLimit(BigDecimal balance) {
        if (balance.compareTo(MAX_MONEY) > 0) {
            throw new TransactionException(
                    "BALANCE_LIMIT_EXCEEDED",
                    "Il movimento supera la capacità del saldo"
            );
        }
    }

    public BigDecimal requireBalanceForUpdate(Long accountId) {
        return accounts.findBalanceForUpdate(accountId)
                .orElseThrow(this::accountNotFound);
    }

    public void validateAccountExists(Long accountId) {
        validateAccountId(accountId);

        if (!accounts.existsById(accountId)) {
            throw accountNotFound();
        }
    }

    public void validateLimit(int limit) {
        if (limit <= 0) {
            throw invalidTransaction(
                    "Il numero di transazioni deve essere positivo"
            );
        }
    }

    private TransactionException accountNotFound() {
        return new TransactionException(
                "ACCOUNT_NOT_FOUND",
                "Conto non trovato"
        );
    }

    private TransactionException invalidTransaction(String message) {
        return new TransactionException(
                "INVALID_TRANSACTION_DATA",
                message
        );
    }
}
