package org.yasmani.io.creditsimulator.credit.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.credit.domain.model.CreditApplication;
import org.yasmani.io.creditsimulator.credit.domain.port.out.CreditApplicationRepositoryPort;

@Repository
public class CreditApplicationPersistenceAdapter implements CreditApplicationRepositoryPort {

  @PersistenceContext(unitName = "credit")
  private EntityManager entityManager;

  @Override
  @Transactional(transactionManager = "creditTransactionManager")
  public CreditApplication register(CreditApplication value) {
    var entity = new CreditApplicationEntity(value);
    entityManager.persist(entity);
    entityManager.flush();
    return entity.toDomain();
  }
}
