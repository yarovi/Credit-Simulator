package org.yasmani.io.creditsimulator.credit.infrastructure.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.yasmani.io.creditsimulator.access.application.GenerarAccessTokenUseCase;

import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.DisbursementRequest;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.DisbursementResponse;
import org.yasmani.io.creditsimulator.credit.application.usecase.DesembolsarCreditoUseCase;
import org.yasmani.io.creditsimulator.shared.infrastructure.error.ProblemDetailFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/v1/creditos/desembolsos")
@SecurityRequirement(name = "AccessToken")
public class DisbursementController {
  private static final Logger log = LoggerFactory.getLogger(DisbursementController.class);
  private final GenerarAccessTokenUseCase tokens;
  private final DesembolsarCreditoUseCase desembolso;

  public DisbursementController(GenerarAccessTokenUseCase tokens, DesembolsarCreditoUseCase desembolso) {
    this.tokens = tokens;
    this.desembolso = desembolso;
  }

  @PostMapping
  public ResponseEntity<?> desembolsar(
      @RequestHeader(value = "X-Access-Token", required = false) String token,
      @Valid @RequestBody DisbursementRequest request) {
    var customerId = tokens.validate(token);
    if (customerId.isEmpty()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .header(HttpHeaders.WWW_AUTHENTICATE, "AccessToken realm=\"credit-simulator\"")
          .contentType(MediaType.APPLICATION_PROBLEM_JSON)
          .body(ProblemDetailFactory.unauthorized());
    }
    var result = desembolso.execute(customerId.get(), request.getDestinationAccountId(),
        Boolean.TRUE.equals(request.getTermsAccepted()));
    var response = new DisbursementResponse();
    response.setApplicationId(result.applicationId());
    response.setDisbursementId(result.disbursementId());
    response.setStatus(DisbursementResponse.StatusEnum.valueOf(result.status()));
    response.setMessage("DISBURSED".equals(result.status())
        ? "Desembolso realizado correctamente." : "No fue posible realizar el desembolso.");
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
      DesembolsarCreditoUseCase.SolicitudInvalidaException.class})
  public ResponseEntity<ProblemDetail> badRequest(Exception ex) {
    return problem(ProblemDetailFactory.badRequest());
  }

  @ExceptionHandler(DesembolsarCreditoUseCase.RecursoNoDisponibleException.class)
  public ResponseEntity<ProblemDetail> notFound(Exception ex) {
    return problem(ProblemDetailFactory.notFound());
  }

  @ExceptionHandler({DesembolsarCreditoUseCase.ConflictoException.class, ConcurrencyFailureException.class})
  public ResponseEntity<ProblemDetail> conflict(Exception ex) {
    return problem(ProblemDetailFactory.conflict());
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> internalError(Exception ex) {
    log.error("Error procesando desembolso", ex);
    return problem(ProblemDetailFactory.internalError());
  }

  private ResponseEntity<ProblemDetail> problem(ProblemDetail detail) {
    return ResponseEntity.status(detail.getStatus()).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(detail);
  }
}
