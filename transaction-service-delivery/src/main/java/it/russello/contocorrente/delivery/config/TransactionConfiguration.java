package it.russello.contocorrente.delivery.config;

import it.russello.contocorrente.domain.port.in.TransactionPort;
import it.russello.contocorrente.domain.port.out.AccountBalancePort;
import it.russello.contocorrente.domain.port.out.BalanceChangePublisher;
import it.russello.contocorrente.domain.port.out.TransactionStore;
import it.russello.contocorrente.domain.usecase.TransactionUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TransactionConfiguration {

    @Bean
    public TransactionPort transactionPort(
            AccountBalancePort accounts,
            TransactionStore transactions,
            BalanceChangePublisher publisher) {

        return new TransactionUseCase(
                accounts,
                transactions,
                publisher
        );
    }
}