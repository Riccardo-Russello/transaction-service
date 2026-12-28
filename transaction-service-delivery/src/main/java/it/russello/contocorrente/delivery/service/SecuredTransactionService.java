package it.russello.contocorrente.delivery.service;

import it.russello.contocorrente.delivery.dto.*;
import it.russello.contocorrente.delivery.exception.ApiException;
import it.russello.contocorrente.domain.entity.TransactionType;
import it.russello.contocorrente.domain.exception.TransactionException;
import it.russello.contocorrente.domain.model.TransactionCommand;
import it.russello.contocorrente.domain.port.in.CreateTransactionPort;
import it.russello.contocorrente.domain.port.in.GetTransactionPort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class SecuredTransactionService {

    private final CreateTransactionPort createTransactionPort;
    private final GetTransactionPort getTransactionPort;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    @PreAuthorize("""
            hasRole('admin') or \
            (hasRole('user') and \
            @accountSecurity.isOwner(#accountId, authentication))
            """)
    public AccountTransactionResponse createTransaction(
            @P("accountId") Long accountId,
            AccountTransactionRequest request) {

        TransactionCommand command = new TransactionCommand(
                request.amount(),
                request.type(),
                request.to()
        );

        return execute(() -> AccountTransactionResponse.from(
                createTransactionPort.createTransaction(accountId, command)
        ));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    @PreAuthorize("""
            hasRole('admin') or \
            (hasRole('user') and \
            @accountSecurity.isOwner(#sourceAccountId, authentication))
            """)
    public TransferResponse transfer(
            @P("sourceAccountId") Long sourceAccountId,
            TransferRequest request) {

        TransactionCommand command = new TransactionCommand(
                request.amount(),
                TransactionType.TRANSFER,
                request.destinationAccountId()
        );

        return execute(() -> TransferResponse.from(
                createTransactionPort.createTransaction(sourceAccountId, command)
        ));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("""
            hasRole('admin') or \
            (hasRole('user') and \
            @accountSecurity.isOwner(#accountId, authentication))
            """)
    public List<TransactionListResponse> getLastNTransactions(
            @P("accountId") Long accountId,
            int limit) {

        return execute(() -> getTransactionPort
                .getLastNTransactions(accountId, limit)
                .stream()
                .map(TransactionListResponse::from)
                .toList());
    }

    private <T> T execute(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (TransactionException ex) {

            HttpStatus status = switch (ex.getCode()) {
                case "INVALID_TRANSACTION_DATA" -> HttpStatus.BAD_REQUEST;
                case "ACCOUNT_NOT_FOUND" -> HttpStatus.NOT_FOUND;
                case "INSUFFICIENT_BALANCE",
                     "BALANCE_LIMIT_EXCEEDED" -> HttpStatus.CONFLICT;
                default -> throw ex;
            };

            throw new ApiException(
                    status,
                    ex.getCode(),
                    ex.getMessage()
            );
        }
    }
}
