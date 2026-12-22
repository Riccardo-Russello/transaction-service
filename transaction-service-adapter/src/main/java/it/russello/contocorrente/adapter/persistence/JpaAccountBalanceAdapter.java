package it.russello.contocorrente.adapter.persistence;

import it.russello.contocorrente.adapter.entity.Account;
import it.russello.contocorrente.adapter.repository.AccountRepository;
import it.russello.contocorrente.domain.port.out.AccountBalancePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JpaAccountBalanceAdapter implements AccountBalancePort {

    private final AccountRepository accountRepository;

    @Override
    public Optional<BigDecimal> findBalanceForUpdate(Long accountId) {
        return accountRepository.findByIdForUpdate(accountId)
                .map(Account::getBalance);
    }

    @Override
    public boolean existsById(Long accountId) {
        return accountRepository.existsById(accountId);
    }
}