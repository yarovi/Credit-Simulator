package org.yasmani.io.creditsimulator.customer.domain.port;

import java.util.Optional;
import java.util.UUID;

public interface CustomerIdentityRepositoryPort {
  Optional<UUID> findActiveCustomerId(
      String issuer,
      String subject
  );
}
