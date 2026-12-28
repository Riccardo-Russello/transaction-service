package it.russello.contocorrente.domain.usecase;

import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.model.TransactionRecord;
import it.russello.contocorrente.domain.model.TransactionResult;
import it.russello.contocorrente.domain.port.in.CreateTransactionPort;
import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import it.russello.contocorrente.domain.port.out.TransactionStore;
import it.russello.contocorrente.domain.validation.TransactionValidator;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

@RequiredArgsConstructor
public class CreateTransactionUseCase implements CreateTransactionPort {

    private final TransactionValidator validator;
    private final TransactionStore transactions;
    private final BalanceChangePublisher publisher;

    @Override
    public TransactionResult createTransaction(
            Long accountId,
            TransactionCommand command) {

        validator.validateTransaction(accountId, command);

        BigDecimal amount = command.amount().setScale(2);

        if (command.type() == TransactionType.TRANSFER) {
            return transfer(
                    accountId,
                    command.destinationAccountId(),
                    amount
            );
        }

        BigDecimal currentBalance =
                validator.requireBalanceForUpdate(accountId);

        BigDecimal signedAmount;

        if (command.type() == TransactionType.WITHDRAWAL) {
            validator.validateSufficientBalance(currentBalance, amount);
            signedAmount = amount.negate();
        } else {
            signedAmount = amount;
        }

        BigDecimal newBalance = currentBalance.add(signedAmount);

        validator.validateBalanceLimit(newBalance);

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

        boolean sourceFirst = sourceId < destinationId;

        BigDecimal first = validator.requireBalanceForUpdate(
                sourceFirst ? sourceId : destinationId
        );

        BigDecimal second = validator.requireBalanceForUpdate(
                sourceFirst ? destinationId : sourceId
        );

        BigDecimal sourceBalance = sourceFirst ? first : second;
        BigDecimal destinationBalance = sourceFirst ? second : first;

        validator.validateSufficientBalance(sourceBalance, amount);

        sourceBalance = sourceBalance.subtract(amount);
        destinationBalance = destinationBalance.add(amount);

        validator.validateBalanceLimit(destinationBalance);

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
}
