package org.yasmani.io.creditsimulator.access.infrastructure.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.EligibilityResponse;
import org.yasmani.io.creditsimulator.credit.application.usecase.ConsultarElegibilidadUseCase;
import org.yasmani.io.creditsimulator.customer.application.usecase.ResolveCustomerIdentityUseCase;
import org.yasmani.io.creditsimulator.shared.infrastructure.error.ProblemDetailFactory;

@RestController
@RequestMapping("/api/v1/creditos/consultas/v2")
public class AccessController {
  private final ConsultarElegibilidadUseCase eligibility;
  private final ResolveCustomerIdentityUseCase identity;

  public AccessController(ConsultarElegibilidadUseCase eligibility, ResolveCustomerIdentityUseCase identity) {
    this.eligibility = eligibility;
    this.identity = identity;
  }

  @PostMapping
  @SecurityRequirement(name = "OAuth2", scopes = {"openid"})
  public ResponseEntity<?> consultar(@AuthenticationPrincipal Jwt jwt) {
    var customerId = identity.execute(jwt.getClaimAsString("iss"), jwt.getSubject());
    if (customerId.isEmpty()) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(ProblemDetailFactory.forbidden());
    }
    boolean available = eligibility.execute(customerId.get())
        .map(result -> result.hasActiveOffers()).orElse(false);
    return ResponseEntity.ok(new EligibilityResponse()
        .result(available ? EligibilityResponse.ResultEnum.OFFERS_AVAILABLE : EligibilityResponse.ResultEnum.NO_OFFERS_AVAILABLE)
        .message(available ? "Tienes ofertas disponibles." : "Por el momento no hay ofertas disponibles."));
  }
}
