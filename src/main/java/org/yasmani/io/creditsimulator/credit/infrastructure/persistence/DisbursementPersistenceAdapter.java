package org.yasmani.io.creditsimulator.credit.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.credit.domain.model.Disbursement;
import org.yasmani.io.creditsimulator.credit.domain.port.out.DisbursementRepositoryPort;

@Repository
public class DisbursementPersistenceAdapter implements DisbursementRepositoryPort {

  @PersistenceContext(unitName = "credit")
  private EntityManager entityManager;

  @Override
  @Transactional(transactionManager = "creditTransactionManager")
  public Disbursement register(Disbursement value) {
    var entity = new DisbursementEntity(value);
    entityManager.persist(entity);
    entityManager.flush();
    return entity.toDomain();
  }
}
