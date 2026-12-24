package it.russello.contocorrente.domain.usecase;

import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.exception.TransactionException;
import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.model.TransactionRecord;
import it.russello.contocorrente.domain.model.TransactionResult;
import it.russello.contocorrente.domain.port.in.TransactionPort;
import it.russello.contocorrente.domain.port.out.AccountBalancePort;
import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import it.russello.contocorrente.domain.port.out.TransactionStore;

import java.math.BigDecimal;
import java.util.List;

public class TransactionUseCase implements TransactionPort {

    private static final BigDecimal MAX_MONEY =
            new BigDecimal("9999999999999.99");

    private final AccountBalancePort accounts;
    private final TransactionStore transactions;
    private final BalanceChangePublisher publisher;

    public TransactionUseCase(
            AccountBalancePort accounts,
            TransactionStore transactions,
            BalanceChangePublisher publisher) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.publisher = publisher;
    }

    @Override
    public TransactionResult createTransaction(
            Long accountId,
            TransactionCommand command) {

        if (accountId == null || accountId <= 0) {
            throw invalidTransaction("Id del conto deve essere positivo");
        }

        if (command == null || command.type() == null
                || command.amount() == null
                || command.amount().signum() <= 0
                || command.amount().scale() > 2
                || command.amount().compareTo(MAX_MONEY) > 0) {
            throw invalidTransaction("Dati del movimento non validi");
        }

        BigDecimal amount = command.amount().setScale(2);

        if (command.type() == TransactionType.TRANSFER) {
            return transfer(
                    accountId,
                    command.destinationAccountId(),
                    amount
            );
        }

        if (command.destinationAccountId() != null) {
            throw invalidTransaction("Destinatario non ammesso");
        }

        BigDecimal currentBalance = requireBalanceForUpdate(accountId);

        BigDecimal newBalance;
        BigDecimal signedAmount;

        switch (command.type()) {
            case DEPOSIT -> {
                newBalance = currentBalance.add(amount);
                signedAmount = amount;

                if (newBalance.compareTo(MAX_MONEY) > 0) {
                    throw new TransactionException(
                            "BALANCE_LIMIT_EXCEEDED",
                            "Versamento supera la capacità del saldo"
                    );
                }
            }

            case WITHDRAWAL -> {
                if (currentBalance.compareTo(amount) < 0) {
                    throw new TransactionException(
                            "INSUFFICIENT_BALANCE",
                            "Saldo insufficiente"
                    );
                }

                newBalance = currentBalance.subtract(amount);
                signedAmount = amount.negate();
            }

            default -> throw invalidTransaction("Movimento non valido");
        }

        TransactionRecord saved = transactions.save(
                accountId,
                new TransactionCommand(amount, command.type(), null)
        );

        publisher.publish(accountId, signedAmount);

        return new TransactionResult(saved, newBalance, null);
    }

    private TransactionResult transfer(
            Long sourceId,
            Long destinationId,
            BigDecimal amount) {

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

        boolean sourceFirst = sourceId < destinationId;

        BigDecimal first = requireBalanceForUpdate(
                sourceFirst ? sourceId : destinationId
        );

        BigDecimal second = requireBalanceForUpdate(
                sourceFirst ? destinationId : sourceId
        );

        BigDecimal sourceBalance = sourceFirst ? first : second;
        BigDecimal destinationBalance = sourceFirst ? second : first;

        if (sourceBalance.compareTo(amount) < 0) {
            throw new TransactionException(
                    "INSUFFICIENT_BALANCE",
                    "Saldo insufficiente al trasferimento"
            );
        }

        sourceBalance = sourceBalance.subtract(amount);
        destinationBalance = destinationBalance.add(amount);

        if (destinationBalance.compareTo(MAX_MONEY) > 0) {
            throw new TransactionException(
                    "BALANCE_LIMIT_EXCEEDED",
                    "Il trasferimento supera la capacità del saldo"
            );
        }

        TransactionRecord saved = transactions.save(
                sourceId,
                new TransactionCommand(
                        amount,
                        TransactionType.TRANSFER,
                        destinationId
                )
        );

        publisher.publish(sourceId, amount.negate());
        publisher.publish(destinationId, amount);

        return new TransactionResult(
                saved,
                sourceBalance,
                destinationBalance
        );
    }

    @Override
    public List<TransactionRecord> getLastFiveTransactions(
            Long accountId) {

        if (!accounts.existsById(accountId)) {
            throw accountNotFound();
        }

        return transactions.findLastFiveByAccountId(accountId);
    }

    private BigDecimal requireBalanceForUpdate(Long accountId) {
        return accounts.findBalanceForUpdate(accountId)
                .orElseThrow(this::accountNotFound);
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
