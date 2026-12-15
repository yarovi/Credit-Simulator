package org.yasmani.io.creditsimulator.credit.application.usecase;

import org.springframework.stereotype.Service;
import org.yasmani.io.creditsimulator.credit.domain.model.EligibilityResult;
import org.yasmani.io.creditsimulator.credit.domain.port.out.CreditOfferRepositoryPort;
import org.yasmani.io.creditsimulator.customer.domain.port.CustomerRepositoryPort;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class ConsultarElegibilidadUseCase {

  private final CustomerRepositoryPort customerRepositoryPort;
  private final CreditOfferRepositoryPort creditOfferRepositoryPort;

  public ConsultarElegibilidadUseCase(
      CustomerRepositoryPort customerRepositoryPort,
      CreditOfferRepositoryPort creditOfferRepositoryPort
  ) {
    this.customerRepositoryPort = customerRepositoryPort;
    this.creditOfferRepositoryPort = creditOfferRepositoryPort;
  }

  // Alternativa A: consulta por documento para pruebas locales.
  public Optional<EligibilityResult> execute(String documentNumber) {
    return customerRepositoryPort.findByDocumentNumber(documentNumber)
        .map(customer -> consultarOfertas(customer.id()));
  }

  // Alternativa B: consulta mediante identidad autenticada.
  public Optional<EligibilityResult> execute(UUID customerId) {
    return customerRepositoryPort.findById(customerId)
        .map(customer -> consultarOfertas(customer.id()));
  }

  private EligibilityResult consultarOfertas(UUID customerId) {

    var now = OffsetDateTime.now(Clock.systemUTC());

    var offers = creditOfferRepositoryPort
        .findActiveByCustomerId(customerId, now);

    return new EligibilityResult(
        customerId,
        !offers.isEmpty(),
        offers.size()
    );
  }
}