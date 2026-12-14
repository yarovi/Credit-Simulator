package org.yasmani.io.creditsimulator.credit.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CreditApplication(
    UUID id,
    UUID customerId,
    UUID offerId,
    UUID destinationAccountId,
    boolean termsAccepted,
    OffsetDateTime termsAcceptedAt,
    String status,
    OffsetDateTime createdAt
) {
}
