package it.russello.contocorrente.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.jayway.jsonpath.JsonPath;
import it.russello.contocorrente.adapter.entity.Account;
import it.russello.contocorrente.adapter.entity.AccountTransaction;
import it.russello.contocorrente.adapter.entity.Person;
import it.russello.contocorrente.adapter.repository.AccountRepository;
import it.russello.contocorrente.adapter.repository.AccountTransactionRepository;
import it.russello.contocorrente.domain.entity.TransactionType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static it.russello.contocorrente.support.TestJwt.admin;
import static it.russello.contocorrente.support.TestJwt.user;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@EnableWireMock(@ConfigureWireMock(
        name = "account-service",
        baseUrlProperties = "clients.account.base-url",
        filesUnderClasspath = "wiremock"
))
@AutoConfigureMockMvc
@Transactional
public class TransactionControllerIT {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private AccountTransactionRepository transactionRepository;
    @Autowired
    private EntityManager entityManager;
    @InjectWireMock("account-service")
    private WireMockServer accountMock;

    private Account source;
    private Account destination;

    @BeforeEach
    void setUp() {
        accountMock.resetAll();
        Person person = new Person("Mario", "Rossi", LocalDate.of(1990, 5, 15));
        person.setUsername("mario.rossi");
        person.setPassword("passwmario");
        entityManager.persist(person);
        entityManager.flush();
        source = new Account(person, "ACC-001");
        accountRepository.saveAndFlush(source);
        destination = new Account(person, "ACC-002");
        accountRepository.saveAndFlush(destination);
        entityManager.clear();
    }

    private void setInitialBalance(Account account, BigDecimal amount) {
        Account managed = accountRepository.findById(account.getId()).orElseThrow();
        managed.setBalance(amount);
        entityManager.flush();
    }

    @ParameterizedTest
    @CsvSource({"DEPOSIT, 125.00", "WITHDRAWAL, 75.00"})
    void createTransaction(String type, BigDecimal expectedBalance) throws Exception {
        setInitialBalance(source, new BigDecimal("100.00"));
        long counterBefore = transactionRepository.count();
        var response = mockMvc.perform(post("/api/account/{id}/transaction", source.getId()).with(admin(source.getPerson().getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "amount": 25.00,
                                    "type": "%s"
                                }
                                """.formatted(type)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value(type))
                .andExpect(jsonPath("$.amount").value(25.00))
                .andExpect(jsonPath("$.occurredAt").isNotEmpty())
                .andExpect(jsonPath("$.sourceAccountId").value(source.getId()))
                .andExpect(jsonPath("$.balance").value(expectedBalance.doubleValue()))
                .andExpect(jsonPath("$.destinationAccountId").doesNotExist())
                .andExpect(jsonPath("$.destinationBalance").doesNotExist())
                .andReturn();
        entityManager.flush();
        entityManager.clear();
        Number id = JsonPath.read(response.getResponse().getContentAsString(), "$.id");
        AccountTransaction saved = transactionRepository.findById(id.longValue()).orElseThrow();

        assertEquals(counterBefore + 1, transactionRepository.count());
        assertEquals(TransactionType.valueOf(type), saved.getType());
        assertEquals(0, new BigDecimal("25.00").compareTo(saved.getAmount()));
        assertEquals(source.getId(), saved.getAccount().getId());
        assertNull(saved.getDestinationAccount());
        assertEquals(0, new BigDecimal("100.00").compareTo(
                accountRepository.findById(source.getId()).orElseThrow().getBalance()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void transfer(boolean dedicatedEndpoint) throws Exception {
        setInitialBalance(source, new BigDecimal("100.00"));
        setInitialBalance(destination, new BigDecimal("50.00"));
        long counterBefore = transactionRepository.count();
        String url = "/api/account/{id}/transaction" + (dedicatedEndpoint ? "/transfer" : "");
        String json = dedicatedEndpoint ? """
                {
                    "destinationAccountId": %d,
                    "amount": 25.00
                }
                """.formatted(destination.getId())
                : """
                {
                    "type": "TRANSFER",
                    "to": %d,
                    "amount": 25.00
                }
                """.formatted(destination.getId());
        var response = mockMvc.perform(post(url, source.getId()).with(admin(source.getPerson().getId()))
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.type").value("TRANSFER"))
                .andExpect(jsonPath("$.amount").value(25.00))
                .andExpect(jsonPath("$.occurredAt").isNotEmpty())
                .andExpect(jsonPath("$.sourceAccountId").value(source.getId()))
                .andExpect(jsonPath("$.destinationAccountId").value(destination.getId()))
                .andExpect(jsonPath("$.balance").value(75.00))
                .andExpect(jsonPath("$.destinationBalance").value(75.00))
                .andReturn();
        entityManager.flush();
        entityManager.clear();

        Number id = JsonPath.read(response.getResponse().getContentAsString(), "$.id");
        AccountTransaction saved = transactionRepository.findById(id.longValue()).orElseThrow();

        assertEquals(counterBefore + 1, transactionRepository.count());
        assertEquals(TransactionType.TRANSFER, saved.getType());
        assertEquals(0, new BigDecimal("25.00").compareTo(saved.getAmount()));
        assertEquals(source.getId(), saved.getAccount().getId());
        assertEquals(destination.getId(), saved.getDestinationAccount().getId());
        assertNotNull(saved.getOccurredAt());
        assertEquals(0, new BigDecimal("100.00").compareTo(
                accountRepository.findById(source.getId()).orElseThrow().getBalance()));
        assertEquals(0, new BigDecimal("50.00").compareTo(
                accountRepository.findById(destination.getId()).orElseThrow().getBalance()));
    }

    @ParameterizedTest
    @CsvSource({", 5", "2, 2", "6, 6", "10, 7"})
    void getLastNTransactionsReturnsLatestFirst(String limit, int expectedCount) throws Exception {
        var transactions = new ArrayList<AccountTransaction>();
        for (int i = 1; i <= 6; i++) {
            transactions.add(transactionRepository.saveAndFlush(
                    new AccountTransaction(source, TransactionType.DEPOSIT, BigDecimal.valueOf(i))));
        }
        transactions.add(transactionRepository.saveAndFlush(
                new AccountTransaction(destination, source, new BigDecimal("10.00"))));
        transactionRepository.saveAndFlush(
                new AccountTransaction(destination, TransactionType.DEPOSIT, new BigDecimal("99.00")));
        transactions.sort(Comparator.comparing(AccountTransaction::getOccurredAt)
                .thenComparing(AccountTransaction::getId)
                .reversed());
        entityManager.clear();
        var request = get("/api/account/{id}/transaction", source.getId()).with(user(9001L));
        if (limit != null) {
            request.param("limit", limit);
        }
        var result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(expectedCount));
        verifyAccountLookup(source.getId());
        for (int i = 0; i < expectedCount; i++) {
            AccountTransaction expected = transactions.get(i);
            String path = "$[" + i + "]";
            result.andExpect(jsonPath(path + ".id").value(expected.getId()))
                    .andExpect(jsonPath(path + ".type").value(expected.getType().name()))
                    .andExpect(jsonPath(path + ".amount")
                            .value(expected.getAmount().doubleValue()))
                    .andExpect(jsonPath(path + ".occurredAt").isNotEmpty())
                    .andExpect(jsonPath(path + ".sourceAccountId")
                            .value(expected.getAccount().getId()));
            if (expected.getDestinationAccount() == null) {
                result.andExpect(jsonPath(path + ".destinationAccountId").doesNotExist());
            } else {
                result.andExpect(jsonPath(path + ".destinationAccountId")
                        .value(expected.getDestinationAccount().getId()));
            }
        }
    }

    @Test
    void getLastNTransactionsWithNegativeLimit() throws Exception {
        mockMvc.perform(
                        get("/api/account/{id}/transaction", source.getId())
                                .param("limit", "-1")
                                .with(user(9001L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSACTION_DATA"));
    }

    @Test
    void getLastNTransactionsEmpty() throws Exception {
        mockMvc.perform(get("/api/account/{id}/transaction", source.getId()).with(admin(source.getPerson().getId())))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getLastNTransactionsForbiddenForNonOwner() throws Exception {
        mockMvc.perform(
                        get("/api/account/{id}/transaction", source.getId()).with(user(9002L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        verifyAccountLookup(source.getId());
    }

    @ParameterizedTest
    @CsvSource({
            "900001, 403, ACCESS_DENIED",
            "900002, 503, UPSTREAM_UNAVAILABLE"
    })
    void getLastNTransactionsWhenAccountLookupFails(
            long accountId, int expectedStatus, String expectedCode) throws Exception {
        mockMvc.perform(
                        get("/api/account/{id}/transaction", accountId).with(user(9001L)))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(expectedCode));

        verifyAccountLookup(accountId);
    }

    private void verifyAccountLookup(long accountId) {
        accountMock.verify(1, getRequestedFor(urlPathEqualTo("/api/account/" + accountId))
                .withHeader("Authorization", equalTo("Bearer token")));
        assertTrue(accountMock.findAllUnmatchedRequests().isEmpty(),
                "La richiesta ad account-service deve corrispondere a un mapping JSON");
    }

    @ParameterizedTest
    @CsvSource({"WITHDRAWAL, 100.00, 100.01, INSUFFICIENT_BALANCE",
            "DEPOSIT, 9999999999999.99, 0.01, BALANCE_LIMIT_EXCEEDED"})
    void transactionConflictLeavesDatabaseUnchanged(String type, BigDecimal initialBalance, BigDecimal amount, String code) throws Exception {
        setInitialBalance(source, initialBalance);
        long before = transactionRepository.count();
        mockMvc.perform(post("/api/account/{id}/transaction", source.getId())
                        .with(admin(source.getPerson().getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"%s","amount":%s}
                                """.formatted(type, amount.toPlainString())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(code));
        assertStateUnchanged(initialBalance, BigDecimal.ZERO, before);
    }

    @ParameterizedTest
    @CsvSource({"false, FUNDS, 409, INSUFFICIENT_BALANCE",
            "true,  FUNDS, 409, INSUFFICIENT_BALANCE",
            "false, LIMIT, 409, BALANCE_LIMIT_EXCEEDED",
            "true,  LIMIT, 409, BALANCE_LIMIT_EXCEEDED",
            "false, SAME, 400, INVALID_TRANSACTION_DATA",
            "true,  SAME, 400, INVALID_TRANSACTION_DATA"})
    void transferErrorLeavesDatabaseUnchanged(boolean dedicatedEndpoint, String scenario, int expectedStatus, String code) throws Exception {
        BigDecimal sourceBalance = new BigDecimal("100.00");
        BigDecimal destinationBalance = scenario.equals("LIMIT")
                ? new BigDecimal("9999999999999.99")
                : new BigDecimal("50.00");
        setInitialBalance(source, sourceBalance);
        setInitialBalance(destination, destinationBalance);
        Long targetId = scenario.equals("SAME") ? source.getId() : destination.getId();
        String amount = scenario.equals("FUNDS") ? "100.01" : "0.01";
        long before = transactionRepository.count();
        String url = "/api/account/{id}/transaction" + (dedicatedEndpoint ? "/transfer" : "");
        String json = dedicatedEndpoint ? """
                {"destinationAccountId":%d,"amount":%s}
                """.formatted(targetId, amount)
                : """
                {"type":"TRANSFER","to":%d,"amount":%s}
                """.formatted(targetId, amount);
        mockMvc.perform(post(url, source.getId())
                        .with(admin(source.getPerson().getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.code").value(code));
        assertStateUnchanged(sourceBalance, destinationBalance, before);
    }

    @ParameterizedTest
    @CsvSource({"false, false",
            "false, true",
            "true, false",
            "true, true"})
    void transferWithMissingAccount(boolean dedicatedEndpoint, boolean missingDestination) throws Exception {
        Long sourceId = missingDestination ? source.getId() : Long.MAX_VALUE;
        Long targetId = missingDestination ? Long.MAX_VALUE : destination.getId();
        long before = transactionRepository.count();
        String url = "/api/account/{id}/transaction" + (dedicatedEndpoint ? "/transfer" : "");
        String json = dedicatedEndpoint
                ? """
                {"destinationAccountId":%d,"amount":10.00}
                """.formatted(targetId)
                : """
                {"type":"TRANSFER","to":%d,"amount":10.00}
                """.formatted(targetId);
        mockMvc.perform(post(url, sourceId)
                        .with(admin(source.getPerson().getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
        assertStateUnchanged(BigDecimal.ZERO, BigDecimal.ZERO, before);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CREATE", "LIST"})
    void transactionWithMissingAccount(String operation) throws Exception {
        long before = transactionRepository.count();
        var request = operation.equals("LIST")
                ? get("/api/account/{id}/transaction", Long.MAX_VALUE)
                : post("/api/account/{id}/transaction", Long.MAX_VALUE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"type":"DEPOSIT","amount":10.00}
                        """);
        mockMvc.perform(request.with(admin(source.getPerson().getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
        assertStateUnchanged(BigDecimal.ZERO, BigDecimal.ZERO, before);
    }

    private void assertStateUnchanged(BigDecimal expectedSource, BigDecimal expectedDestination, long expectedTransactions) {
        entityManager.clear();
        assertEquals(0, expectedSource.compareTo(accountRepository.findById(source.getId()).orElseThrow().getBalance()));
        assertEquals(0, expectedDestination.compareTo(accountRepository.findById(destination.getId()).orElseThrow().getBalance()));
        assertEquals(expectedTransactions, transactionRepository.count());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void listIncludesIncomingAndOutgoingTransactions(boolean incoming) throws Exception {
        AccountTransaction movement = incoming
                ? new AccountTransaction(destination, source, new BigDecimal("1.00"))
                : new AccountTransaction(source, TransactionType.DEPOSIT, new BigDecimal("1.00"));
        transactionRepository.saveAndFlush(movement);

        mockMvc.perform(get("/api/account/{id}/transaction", source.getId())
                        .with(admin(source.getPerson().getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value(incoming ? "TRANSFER" : "DEPOSIT"));
    }
}
