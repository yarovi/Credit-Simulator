package org.yasmani.io.creditsimulator.credit.infrasatructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.credit.domain.model.CreditApplication;
import org.yasmani.io.creditsimulator.credit.domain.model.Disbursement;
import org.yasmani.io.creditsimulator.credit.domain.port.out.CreditApplicationRepositoryPort;
import org.yasmani.io.creditsimulator.credit.domain.port.out.DisbursementRepositoryPort;
import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;
import org.yasmani.io.creditsimulator.account.domain.port.out.AccountTransactionRepositoryPort;
import org.yasmani.io.creditsimulator.credit.infrastructure.persistence.CreditApplicationEntity;
import org.yasmani.io.creditsimulator.credit.infrastructure.persistence.DisbursementEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
@ActiveProfiles("test")
@SpringBootTest
@Transactional(transactionManager = "creditTransactionManager")
class DisbursementPersistenceIntegrationTest {
  @Autowired CreditApplicationRepositoryPort applications;
  @Autowired DisbursementRepositoryPort disbursements;
  @Autowired AccountTransactionRepositoryPort movements;
  @PersistenceContext(unitName = "credit") EntityManager em;

  @Test
  void shouldPersistApplicationDisbursementAndMovement() {
    UUID customer = UUID.fromString("10000000-0000-4000-8000-000000000001");
    UUID account = UUID.fromString("30000000-0000-4000-8000-000000000001");
    UUID offer = (UUID) em.createNativeQuery("select id from credit_offers where customer_id = :customer and currency = 'PEN' order by id limit 1")
        .setParameter("customer", customer).getSingleResult();
    var now = OffsetDateTime.now();
    var amount = new BigDecimal("100.00");
    var application = applications.register(new CreditApplication(UUID.randomUUID(), customer, offer, account, true, now, "DISBURSED", now));
    var disbursement = disbursements.register(new Disbursement(UUID.randomUUID(), application.id(), account, amount, now));
    var movement = movements.register(new AccountTransaction(UUID.randomUUID(), account, disbursement.id(), amount, "CREDIT", now));
    em.clear();
    assertThat(em.find(CreditApplicationEntity.class, application.id()).toDomain().status()).isEqualTo("DISBURSED");
    assertThat(em.find(DisbursementEntity.class, disbursement.id()).toDomain().applicationId()).isEqualTo(application.id());
    assertThat(em.find(org.yasmani.io.creditsimulator.account.infrastructure.persistence.AccountTransactionEntity.class, movement.id()).toDomain().amount()).isEqualByComparingTo(amount);
  }
}
