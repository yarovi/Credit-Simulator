package org.yasmani.io.creditsimulator.customer.application.usecase;

import org.springframework.stereotype.Service;
import org.yasmani.io.creditsimulator.customer.domain.port.CustomerIdentityRepositoryPort;

import java.util.Optional;
import java.util.UUID;
@Service
public class ResolveCustomerIdentityUseCase {
  private final CustomerIdentityRepositoryPort repository;

  public ResolveCustomerIdentityUseCase(
      CustomerIdentityRepositoryPort repository
  ) {
    this.repository = repository;
  }

  public Optional<UUID> execute(
      String issuer,
      String subject
  ) {
    return repository.findActiveCustomerId(
        issuer,
        subject
    );
  }
}
