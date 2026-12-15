package org.yasmani.io.creditsimulator.account.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountTransactionRepositoryPort;

import org.yasmani.io.creditsimulator.account.domain.model.AccountMovement;
import java.util.List;
import java.util.UUID;

@Repository
public class AccountTransactionPersistenceAdapter implements AccountTransactionRepositoryPort {

  @PersistenceContext(unitName = "credit")
  private EntityManager entityManager;

  @Override
  @Transactional(transactionManager = "creditTransactionManager", readOnly = true)
  public List<AccountMovement> findByCustomerId(UUID customerId, UUID accountId) {
    var jpql = """
        select new org.yasmani.io.creditsimulator.account.domain.model.AccountMovement(
          t.id, a.accountNumber, t.transactionType, t.amount, a.currency,
          t.disbursementId, t.createdAt)
        from AccountTransactionEntity t, AccountEntity a
        where t.accountId = a.id and a.customerId = :customerId
        """;
    if (accountId != null) jpql += " and a.id = :accountId";
    var query = entityManager.createQuery(jpql + " order by t.createdAt desc, t.id desc", AccountMovement.class)
        .setParameter("customerId", customerId);
    if (accountId != null) query.setParameter("accountId", accountId);
    return query.getResultList();
  }

  @Override
  @Transactional(transactionManager = "creditTransactionManager")
  public AccountTransaction register(AccountTransaction value) {
    var entity = new AccountTransactionEntity(value);
    entityManager.persist(entity);
    entityManager.flush();
    return entity.toDomain();
  }
}
