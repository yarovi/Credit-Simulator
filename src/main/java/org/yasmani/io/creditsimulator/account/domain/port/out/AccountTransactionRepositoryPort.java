package org.yasmani.io.creditsimulator.account.domain.port.out;

import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;

import org.yasmani.io.creditsimulator.account.domain.model.AccountMovement;
import java.util.List;
import java.util.UUID;

public interface AccountTransactionRepositoryPort {
  List<AccountMovement> findByCustomerId(UUID customerId, UUID accountId);

  AccountTransaction register(AccountTransaction value);
}
