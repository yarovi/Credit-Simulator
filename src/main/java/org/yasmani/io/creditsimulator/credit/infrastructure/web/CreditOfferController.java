
package org.yasmani.io.creditsimulator.credit.infrastructure.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yasmani.io.creditsimulator.access.application.GenerarAccessTokenUseCase;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.CreditOfferResponse;
import org.yasmani.io.creditsimulator.credit.domain.port.out.CreditOfferRepositoryPort;
import org.yasmani.io.creditsimulator.shared.infrastructure.error.ProblemDetailFactory;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@RestController
@RequestMapping("/api/v1/creditos/ofertas")
public class CreditOfferController {

  private static final Logger log =
      LoggerFactory.getLogger(CreditOfferController.class);

  private final GenerarAccessTokenUseCase accessTokenUseCase;
  private final CreditOfferRepositoryPort creditOfferRepository;

  public CreditOfferController(
      GenerarAccessTokenUseCase accessTokenUseCase,
      CreditOfferRepositoryPort creditOfferRepository
  ) {
    this.accessTokenUseCase = accessTokenUseCase;
    this.creditOfferRepository = creditOfferRepository;
  }

  @GetMapping
  @SecurityRequirement(name = "AccessToken")
  public ResponseEntity<?> consultarOfertas(
      @RequestHeader(
          value = "X-Access-Token",
          required = false
      ) String token
  ) {

    var customerId = accessTokenUseCase.validate(token);

    if (customerId.isEmpty()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .header(
              HttpHeaders.WWW_AUTHENTICATE,
              "AccessToken realm=\"credit-simulator\""
          )
          .contentType(MediaType.APPLICATION_PROBLEM_JSON)
          .body(ProblemDetailFactory.unauthorized());
    }

    var offers = creditOfferRepository.findActiveByCustomerId(
        customerId.get(),
        OffsetDateTime.now(ZoneOffset.UTC)
    );

    var response = offers.stream()
        .map(offer -> new CreditOfferResponse()
            .offerCode(offer.offerCode())
            .amount(offer.amount())
            .currency(offer.currency())
            .annualRate(offer.annualRate())
            .termMonths(offer.termMonths())
            .validFrom(offer.validFrom())
            .validUntil(offer.validUntil())
        )
        .toList();

    return ResponseEntity.ok(response);
  }

  @ExceptionHandler(RuntimeException.class)
  public ProblemDetail errorInterno(RuntimeException ex) {

    log.error("Error inesperado al consultar las ofertas", ex);

    return ProblemDetailFactory.internalError();
  }
}
