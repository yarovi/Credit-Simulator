package org.yasmani.io.creditsimulator.account.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AccountMovement(UUID transactionId, String accountNumber,
    String transactionType, BigDecimal amount, String currency,
    UUID disbursementId, OffsetDateTime createdAt) {}
