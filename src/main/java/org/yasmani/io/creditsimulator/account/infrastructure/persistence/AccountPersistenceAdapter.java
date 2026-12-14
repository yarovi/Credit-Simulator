package org.yasmani.io.creditsimulator.account.infrastructure.persistence;


import org.springframework.stereotype.Repository;
import org.yasmani.io.creditsimulator.account.domain.model.Account;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountRepositoryPort;

import java.util.Optional;
import java.util.UUID;

@Repository
public class AccountPersistenceAdapter  implements AccountRepositoryPort {

  private final AccountJpaRepository repository;

  public AccountPersistenceAdapter(
      AccountJpaRepository repository
  ) {
    this.repository = repository;
  }

  @Override
  public Optional<Account> findById(UUID accountId) {
    return repository.findById(accountId)
        .map(this::toDomain);
  }

  @Override
  public Account save(Account account) {

    AccountEntity entity = repository.findById(account.id())
        .orElseThrow(() ->
            new IllegalArgumentException(
                "Cuenta no encontrada: " + account.id()
            )
        );

    if (!entity.getVersion().equals(account.version())) {
      throw new IllegalStateException(
          "La cuenta fue modificada por otra operación"
      );
    }

    entity.setBalance(account.balance());

    AccountEntity saved = repository.saveAndFlush(entity);

    return toDomain(saved);
  }

  private Account toDomain(AccountEntity entity) {
    return new Account(
        entity.getId(),
        entity.getCustomerId(),
        entity.getAccountNumber(),
        entity.getCurrency(),
        entity.getBalance(),
        entity.getStatus(),
        entity.getVersion()
    );
  }
}