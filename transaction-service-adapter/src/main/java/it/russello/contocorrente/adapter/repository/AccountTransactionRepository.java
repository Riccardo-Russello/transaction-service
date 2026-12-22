package it.russello.contocorrente.adapter.repository;

import it.russello.contocorrente.adapter.entity.AccountTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccountTransactionRepository
        extends JpaRepository<AccountTransaction, Long> {

    List<AccountTransaction>
    findTop5ByAccount_IdOrDestinationAccount_IdOrderByOccurredAtDescIdDesc(
            Long sourceAccountId,
            Long destinationAccountId
    );
}
