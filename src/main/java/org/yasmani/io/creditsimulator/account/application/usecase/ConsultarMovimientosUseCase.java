package org.yasmani.io.creditsimulator.account.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.account.domain.model.AccountMovement;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountRepositoryPort;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountTransactionRepositoryPort;
import java.util.List;
import java.util.UUID;

@Service
public class ConsultarMovimientosUseCase {
  private final AccountRepositoryPort accounts;
  private final AccountTransactionRepositoryPort transactions;

  public ConsultarMovimientosUseCase(AccountRepositoryPort accounts, AccountTransactionRepositoryPort transactions) {
    this.accounts = accounts;
    this.transactions = transactions;
  }

  @Transactional(transactionManager = "creditTransactionManager", readOnly = true)
  public List<AccountMovement> execute(UUID customerId, UUID accountId) {
    if (accountId != null && accounts.findById(accountId)
        .filter(a -> customerId.equals(a.customerId())).isEmpty()) {
      throw new CuentaNoDisponibleException();
    }
    return transactions.findByCustomerId(customerId, accountId);
  }

  public static class CuentaNoDisponibleException extends RuntimeException {}
}
