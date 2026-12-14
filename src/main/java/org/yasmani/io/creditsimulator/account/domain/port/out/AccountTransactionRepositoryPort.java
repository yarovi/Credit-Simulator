package org.yasmani.io.creditsimulator.account.domain.port.out;

import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;

public interface AccountTransactionRepositoryPort {
  AccountTransaction register(AccountTransaction value);
}
