package org.yasmani.io.creditsimulator.credit.infrastructure.persistence;

import jakarta.persistence.*;
import org.yasmani.io.creditsimulator.credit.domain.model.Disbursement;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "disbursements")
public class DisbursementEntity {

  @Id
  @Column(name = "id")
  private UUID id;

  @Column(name = "application_id", nullable = false, unique = true)
  private UUID applicationId;

  @Column(name = "account_id", nullable = false)
  private UUID accountId;

  @Column(name = "amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal amount;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  protected DisbursementEntity() {
  }

  public DisbursementEntity(Disbursement value) {
    this.id = value.id();
    this.applicationId = value.applicationId();
    this.accountId = value.accountId();
    this.amount = value.amount();
    this.createdAt = value.createdAt();
  }

  public Disbursement toDomain() {
    return new Disbursement(id, applicationId, accountId, amount, createdAt);
  }
}
