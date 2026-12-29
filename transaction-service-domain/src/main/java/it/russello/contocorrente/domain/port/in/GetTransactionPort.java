package it.russello.contocorrente.domain.port.in;

import it.russello.contocorrente.domain.model.TransactionRecord;

import java.util.List;

public interface GetTransactionPort {

    List<TransactionRecord> getLastNTransactions(
            Long accountId,
            int limit
    );
}
