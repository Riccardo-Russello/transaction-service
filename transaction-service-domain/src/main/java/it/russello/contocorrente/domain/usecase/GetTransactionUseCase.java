package it.russello.contocorrente.domain.usecase;

import it.russello.contocorrente.domain.model.TransactionRecord;
import it.russello.contocorrente.domain.port.in.GetTransactionPort;
import it.russello.contocorrente.domain.port.out.TransactionStore;
import it.russello.contocorrente.domain.validation.TransactionValidator;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class GetTransactionUseCase implements GetTransactionPort {

    private final TransactionValidator validator;
    private final TransactionStore transactions;

    @Override
    public List<TransactionRecord> getLastNTransactions(
            Long accountId,
            int limit) {

        validator.validateLimit(limit);
        validator.validateAccountExists(accountId);

        return transactions.findLastNByAccountId(accountId, limit);
    }
}