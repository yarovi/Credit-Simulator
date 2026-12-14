package org.yasmani.io.creditsimulator.account.domain.port.out;

import org.yasmani.io.creditsimulator.account.domain.model.Account;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepositoryPort {

  Optional<Account> findById(UUID accountId);

  Account save(Account account);
}