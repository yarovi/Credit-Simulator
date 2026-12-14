package org.yasmani.io.creditsimulator.account.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountTransactionRepositoryPort;

@Repository
public class AccountTransactionPersistenceAdapter implements AccountTransactionRepositoryPort {

  @PersistenceContext(unitName = "credit")
  private EntityManager entityManager;

  @Override
  @Transactional(transactionManager = "creditTransactionManager")
  public AccountTransaction register(AccountTransaction value) {
    var entity = new AccountTransactionEntity(value);
    entityManager.persist(entity);
    entityManager.flush();
    return entity.toDomain();
  }
}
