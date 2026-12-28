package it.russello.contocorrente.adapter.persistence;

import it.russello.contocorrente.adapter.entity.Account;
import it.russello.contocorrente.adapter.entity.AccountTransaction;
import it.russello.contocorrente.adapter.repository.AccountRepository;
import it.russello.contocorrente.adapter.repository.AccountTransactionRepository;
import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.model.TransactionRecord;
import it.russello.contocorrente.domain.port.out.TransactionStore;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JpaTransactionStore implements TransactionStore {

    private final AccountRepository accountRepository;
    private final AccountTransactionRepository transactionRepository;

    @Override
    public TransactionRecord save(
            Long sourceAccountId,
            TransactionCommand command) {

        Account source = accountRepository.getReferenceById(
                sourceAccountId
        );

        AccountTransaction transaction;

        if (command.type() == TransactionType.TRANSFER) {
            Account destination = accountRepository.getReferenceById(
                    command.destinationAccountId()
            );

            transaction = new AccountTransaction(
                    source,
                    destination,
                    command.amount()
            );
        } else {
            transaction = new AccountTransaction(
                    source,
                    command.type(),
                    command.amount()
            );
        }

        return toRecord(transactionRepository.save(transaction));
    }

    @Override
    public List<TransactionRecord> findLastNByAccountId(
            Long accountId,
            int limit) {

        return transactionRepository
                .findByAccount_IdOrDestinationAccount_IdOrderByOccurredAtDescIdDesc(
                        accountId,
                        accountId,
                        Limit.of(limit)
                )
                .stream()
                .map(this::toRecord)
                .toList();
    }

    private TransactionRecord toRecord(AccountTransaction transaction) {
        return new TransactionRecord(
                transaction.getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getOccurredAt(),
                transaction.getAccount().getId(),
                transaction.getDestinationAccount() == null
                        ? null
                        : transaction.getDestinationAccount().getId()
        );
    }
}