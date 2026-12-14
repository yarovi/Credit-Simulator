package org.yasmani.io.creditsimulator.credit.infrastructure.persistence;

import jakarta.persistence.*;
import org.yasmani.io.creditsimulator.credit.domain.model.CreditApplication;
import java.util.UUID;
import java.time.OffsetDateTime;

@Entity
@Table(name = "credit_applications")
public class CreditApplicationEntity {

  @Id
  @Column(name = "id")
  private UUID id;

  @Column(name = "customer_id", nullable = false)
  private UUID customerId;

  @Column(name = "offer_id", nullable = false)
  private UUID offerId;

  @Column(name = "destination_account_id", nullable = false)
  private UUID destinationAccountId;

  @Column(name = "terms_accepted", nullable = false)
  private boolean termsAccepted;

  @Column(name = "terms_accepted_at")
  private OffsetDateTime termsAcceptedAt;

  @Column(name = "status", nullable = false, length = 20)
  private String status;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  protected CreditApplicationEntity() {
  }

  public CreditApplicationEntity(CreditApplication value) {
    this.id = value.id();
    this.customerId = value.customerId();
    this.offerId = value.offerId();
    this.destinationAccountId = value.destinationAccountId();
    this.termsAccepted = value.termsAccepted();
    this.termsAcceptedAt = value.termsAcceptedAt();
    this.status = value.status();
    this.createdAt = value.createdAt();
  }

  public CreditApplication toDomain() {
    return new CreditApplication(id, customerId, offerId, destinationAccountId, termsAccepted, termsAcceptedAt, status, createdAt);
  }
}
