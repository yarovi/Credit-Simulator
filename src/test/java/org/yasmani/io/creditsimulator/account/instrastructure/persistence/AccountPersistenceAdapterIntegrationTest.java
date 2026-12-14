package org.yasmani.io.creditsimulator.account.instrastructure.persistence;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.yasmani.io.creditsimulator.account.domain.model.Account;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountRepositoryPort;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class AccountPersistenceAdapterIntegrationTest {

  private static final UUID ACCOUNT_ID =
      UUID.fromString("30000000-0000-4000-8000-000000000001");

  @Autowired
  private AccountRepositoryPort accountRepository;

  @Autowired
  @Qualifier("creditTransactionManager")
  private PlatformTransactionManager creditTransactionManager;

  @Autowired
  @Qualifier("creditEntityManagerFactory")
  private EntityManagerFactory creditEntityManagerFactory;

  @Test
  void shouldFindExistingAccount() {
    var account = accountRepository.findById(ACCOUNT_ID);

    assertThat(account).isPresent();

    var result = account.orElseThrow();

    assertThat(result.customerId()).isEqualTo(
        UUID.fromString("10000000-0000-4000-8000-000000000001")
    );

    assertThat(result.accountNumber()).isEqualTo("ACC-000101");
    assertThat(result.currency()).isEqualTo("PEN");
    assertThat(account.get().balance())
        .isNotNull()
        .isGreaterThanOrEqualTo(BigDecimal.ZERO);
    assertThat(result.status()).isEqualTo("ACTIVE");
    assertThat(result.version()).isNotNull();
  }

  @Test
  void shouldReturnEmptyWhenAccountDoesNotExist() {

    UUID unknownAccountId =
        UUID.fromString("99999999-9999-4999-8999-999999999999");

    var result = accountRepository.findById(unknownAccountId);

    assertThat(result).isEmpty();
  }

  @Test
  void shouldRejectConcurrentAccountUpdate() {

    TransactionTemplate transaction =
        new TransactionTemplate(creditTransactionManager);

    // Primera transacción: leer una versión de la cuenta.
    Account original = transaction.execute(status ->
        accountRepository.findById(ACCOUNT_ID).orElseThrow()
    );

    // Segunda transacción: modificar y confirmar el saldo.
    transaction.executeWithoutResult(status -> {
      Account current = accountRepository.findById(ACCOUNT_ID)
          .orElseThrow();

      Account updated = new Account(
          current.id(),
          current.customerId(),
          current.accountNumber(),
          current.currency(),
          current.balance().add(new BigDecimal("500.00")),
          current.status(),
          current.version()
      );

      accountRepository.save(updated);
    });

    // Tercera transacción: intentar actualizar con una versión antigua.
    assertThatThrownBy(() ->
        transaction.executeWithoutResult(status -> {

          Account stale = new Account(
              original.id(),
              original.customerId(),
              original.accountNumber(),
              original.currency(),
              original.balance().add(new BigDecimal("1500.00")),
              original.status(),
              original.version()
          );

          accountRepository.save(stale);
        })
    ).isInstanceOf(InvalidDataAccessApiUsageException.class)
        .hasMessageContaining("La cuenta fue modificada por otra operación");
  }
}