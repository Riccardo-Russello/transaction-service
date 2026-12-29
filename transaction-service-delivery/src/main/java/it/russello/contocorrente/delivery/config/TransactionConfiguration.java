package it.russello.contocorrente.delivery.config;

import it.russello.contocorrente.domain.port.in.CreateTransactionPort;
import it.russello.contocorrente.domain.port.in.GetTransactionPort;
import it.russello.contocorrente.domain.port.out.AccountBalancePort;
import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import it.russello.contocorrente.domain.port.out.TransactionStore;
import it.russello.contocorrente.domain.usecase.CreateTransactionUseCase;
import it.russello.contocorrente.domain.usecase.GetTransactionUseCase;
import it.russello.contocorrente.domain.validation.TransactionValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TransactionConfiguration {

    @Bean
    public TransactionValidator transactionValidator(
            AccountBalancePort accounts) {

        return new TransactionValidator(accounts);
    }

    @Bean
    public CreateTransactionPort transactionPort(
            TransactionValidator validator,
            TransactionStore transactions,
            BalanceChangePublisher publisher) {

        return new CreateTransactionUseCase(
                validator,
                transactions,
                publisher
        );
    }

    @Bean
    public GetTransactionPort getTransactionPort(
            TransactionValidator validator,
            TransactionStore transactions) {

        return new GetTransactionUseCase(
                validator,
                transactions
        );
    }
}