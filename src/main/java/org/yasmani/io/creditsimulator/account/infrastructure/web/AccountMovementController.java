package org.yasmani.io.creditsimulator.account.infrastructure.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.AccountMovementResponse;
import org.yasmani.io.creditsimulator.account.application.usecase.ConsultarMovimientosUseCase;
import org.yasmani.io.creditsimulator.customer.application.usecase.ResolveCustomerIdentityUseCase;
import org.yasmani.io.creditsimulator.shared.infrastructure.error.ProblemDetailFactory;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cuentas/movimientos")
public class AccountMovementController {
  private final ResolveCustomerIdentityUseCase identity;
  private final ConsultarMovimientosUseCase movements;

  public AccountMovementController(ResolveCustomerIdentityUseCase identity, ConsultarMovimientosUseCase movements) {
    this.identity = identity;
    this.movements = movements;
  }

  @GetMapping
  @SecurityRequirement(name = "OAuth2", scopes = {"openid"})
  public ResponseEntity<?> consultar(@AuthenticationPrincipal Jwt jwt,
      @RequestParam(name = "accountId", required = false) UUID accountId) {
    var customer = identity.execute(jwt.getClaimAsString("iss"), jwt.getSubject());
    if (customer.isEmpty()) return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(ProblemDetailFactory.forbidden());
    return ResponseEntity.ok(movements.execute(customer.get(), accountId).stream()
        .map(m -> new AccountMovementResponse().transactionId(m.transactionId())
            .accountNumber(m.accountNumber()).transactionType(m.transactionType())
            .amount(m.amount()).currency(m.currency()).createdAt(m.createdAt())
            .description(m.disbursementId() != null ? "Desembolso de crédito" :
                ("CREDIT".equals(m.transactionType()) ? "Abono" : "Cargo")))
        .toList());
  }

  @ExceptionHandler(ConsultarMovimientosUseCase.CuentaNoDisponibleException.class)
  public ProblemDetail notFound() { return ProblemDetailFactory.notFound(); }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ProblemDetail badRequest() { return ProblemDetailFactory.badRequest(); }

  @ExceptionHandler(RuntimeException.class)
  public ProblemDetail internalError(RuntimeException ex) {
    LoggerFactory.getLogger(AccountMovementController.class).error("Error al consultar movimientos", ex);
    return ProblemDetailFactory.internalError();
  }
}
