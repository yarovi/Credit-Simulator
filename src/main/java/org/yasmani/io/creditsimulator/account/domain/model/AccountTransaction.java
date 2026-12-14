package org.yasmani.io.creditsimulator.account.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AccountTransaction(
    UUID id,
    UUID accountId,
    UUID disbursementId,
    BigDecimal amount,
    String transactionType,
    OffsetDateTime createdAt
) {
}
