package org.yasmani.io.creditsimulator.account.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "account_transactions")
public class AccountTransactionEntity {

  @Id
  @Column(name = "id")
  private UUID id;

  @Column(name = "account_id", nullable = false)
  private UUID accountId;

  @Column(name = "disbursement_id", unique = true)
  private UUID disbursementId;

  @Column(name = "amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal amount;

  @Column(name = "transaction_type", nullable = false, length = 20)
  private String transactionType;

  @Column(name = "created_at", nullable = false)
  private OffsetDateTime createdAt;

  protected AccountTransactionEntity() {
  }

  public AccountTransactionEntity(AccountTransaction value) {
    this.id = value.id();
    this.accountId = value.accountId();
    this.disbursementId = value.disbursementId();
    this.amount = value.amount();
    this.transactionType = value.transactionType();
    this.createdAt = value.createdAt();
  }

  public AccountTransaction toDomain() {
    return new AccountTransaction(id, accountId, disbursementId, amount, transactionType, createdAt);
  }
}
