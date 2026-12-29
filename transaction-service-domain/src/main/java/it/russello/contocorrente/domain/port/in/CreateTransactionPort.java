package it.russello.contocorrente.domain.port.in;

import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.model.TransactionResult;

import java.util.List;

public interface CreateTransactionPort {

    TransactionResult createTransaction(
            Long accountId,
            TransactionCommand command
    );

}
