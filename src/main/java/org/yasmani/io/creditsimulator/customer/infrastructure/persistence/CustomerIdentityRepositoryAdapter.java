package org.yasmani.io.creditsimulator.customer.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.customer.domain.port.CustomerIdentityRepositoryPort;

import java.util.Optional;
import java.util.UUID;

@Repository
public class CustomerIdentityRepositoryAdapter
    implements CustomerIdentityRepositoryPort {

  @PersistenceContext(unitName = "customer")
  private EntityManager entityManager;

  @Override
  @Transactional(
      transactionManager = "customerTransactionManager",
      readOnly = true
  )
  public Optional<UUID> findActiveCustomerId(
      String issuer,
      String subject
  ) {

    return entityManager.createNativeQuery("""
            SELECT customer_id
            FROM customer_identities
            WHERE issuer = :issuer
              AND subject = :subject
              AND enabled = TRUE
            """, UUID.class)
        .setParameter("issuer", issuer)
        .setParameter("subject", subject)
        .getResultStream()
        .map(UUID.class::cast)
        .findFirst();
  }
}
