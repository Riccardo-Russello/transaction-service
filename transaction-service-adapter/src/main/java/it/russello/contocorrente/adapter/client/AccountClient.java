package it.russello.contocorrente.adapter.client;

import it.russello.contocorrente.adapter.exception.AccountServiceUnavailableException;
import it.russello.contocorrente.adapter.model.AccountResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AccountClient {

    private final RestClient restClient;

    @Value("${clients.account.base-url}")
    private String accountBaseUrl;

    public Optional<AccountResponse> findAccount(
            Long id,
            String token) {

        try {
            AccountResponse account = restClient.get()
                    .uri(accountBaseUrl + "/api/account/{id}", id)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .body(AccountResponse.class);

            if (account == null || account.personId() == null) {
                throw new AccountServiceUnavailableException();
            }

            return Optional.of(account);

        } catch (HttpClientErrorException.Forbidden |
                 HttpClientErrorException.NotFound ex) {
            return Optional.empty();

        } catch (RestClientException ex) {
            throw new AccountServiceUnavailableException();
        }
    }
}