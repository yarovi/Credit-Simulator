package org.yasmani.io.creditsimulator.credit.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record Disbursement(
    UUID id,
    UUID applicationId,
    UUID accountId,
    BigDecimal amount,
    OffsetDateTime createdAt
) {
}
