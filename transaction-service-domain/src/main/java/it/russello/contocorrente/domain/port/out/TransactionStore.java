package it.russello.contocorrente.domain.port.out;

import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.model.TransactionRecord;

import java.util.List;

public interface TransactionStore {

    TransactionRecord save(
            Long sourceAccountId,
            TransactionCommand command
    );

    List<TransactionRecord> findLastNByAccountId(
            Long accountId,
            int limit
    );
}