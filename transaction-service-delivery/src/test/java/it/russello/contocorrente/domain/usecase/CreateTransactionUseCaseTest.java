package it.russello.contocorrente.domain.usecase;

import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.model.TransactionRecord;
import it.russello.contocorrente.domain.port.out.AccountBalancePort;
import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import it.russello.contocorrente.domain.port.out.TransactionStore;
import it.russello.contocorrente.domain.validation.TransactionValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class CreateTransactionUseCaseTest {

    @Test
    void transferLocksAccountsInAscendingOrder() {

        AccountBalancePort accounts = mock(AccountBalancePort.class);
        TransactionStore transactions = mock(TransactionStore.class);
        BalanceChangePublisher publisher = mock(BalanceChangePublisher.class);

        var useCase = new CreateTransactionUseCase(
                new TransactionValidator(accounts),
                transactions,
                publisher
        );

        when(accounts.findBalanceForUpdate(1L))
                .thenReturn(Optional.of(new BigDecimal("50.00")));

        when(accounts.findBalanceForUpdate(2L))
                .thenReturn(Optional.of(new BigDecimal("100.00")));

        var command = new TransactionCommand(
                new BigDecimal("25.00"),
                TransactionType.TRANSFER,
                1L
        );

        when(transactions.save(2L, command))
                .thenReturn(new TransactionRecord(
                        100L,
                        TransactionType.TRANSFER,
                        command.amount(),
                        LocalDateTime.now(),
                        2L,
                        1L
                ));

        var result = useCase.createTransaction(2L, command);

        assertEquals(new BigDecimal("75.00"), result.balance());

        assertEquals(
                new BigDecimal("75.00"),
                result.destinationBalance()
        );

        var order = inOrder(accounts);

        order.verify(accounts).findBalanceForUpdate(1L);
        order.verify(accounts).findBalanceForUpdate(2L);

        verify(publisher).publish(2L, new BigDecimal("-25.00"));
        verify(publisher).publish(1L, new BigDecimal("25.00"));
    }
}
