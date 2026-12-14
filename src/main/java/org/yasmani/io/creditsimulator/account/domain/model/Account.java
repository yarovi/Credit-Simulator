package org.yasmani.io.creditsimulator.account.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public record Account (
    UUID id,
    UUID customerId,
    String accountNumber,
    String currency,
    BigDecimal balance,
    String status,
    Long version
){
}
