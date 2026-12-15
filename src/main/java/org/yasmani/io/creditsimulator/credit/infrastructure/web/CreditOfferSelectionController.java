
package org.yasmani.io.creditsimulator.credit.infrastructure.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yasmani.io.creditsimulator.customer.application.usecase.ResolveCustomerIdentityUseCase;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.SelectionRequest;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.SelectionResponse;
import org.yasmani.io.creditsimulator.credit.application.usecase.SeleccionarOfertaUseCase;
import org.yasmani.io.creditsimulator.shared.infrastructure.error.ProblemDetailFactory;

@RestController
@RequestMapping("/api/v1/creditos/ofertas/selecciones")
public class CreditOfferSelectionController {

  private static final Logger log =
      LoggerFactory.getLogger(CreditOfferSelectionController.class);

  private final ResolveCustomerIdentityUseCase resolveCustomerIdentity;
  private final SeleccionarOfertaUseCase seleccionarOferta;

  public CreditOfferSelectionController(
      ResolveCustomerIdentityUseCase resolveCustomerIdentity,
      SeleccionarOfertaUseCase seleccionarOferta
  ) {
    this.resolveCustomerIdentity = resolveCustomerIdentity;
    this.seleccionarOferta = seleccionarOferta;
  }

  @PostMapping
  @SecurityRequirement(name = "OAuth2", scopes = {"openid"})
  public ResponseEntity<?> seleccionar(
      @AuthenticationPrincipal Jwt jwt,
      @Valid @RequestBody SelectionRequest request
  ) {


    var customerId = resolveCustomerIdentity.execute(jwt.getClaimAsString("iss"), jwt.getSubject());

    if (customerId.isEmpty()) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .contentType(MediaType.APPLICATION_PROBLEM_JSON)
          .body(ProblemDetailFactory.forbidden());
    }

    var selection = seleccionarOferta.execute(
        customerId.get(),
        request.getOfferCode()
    );

    var response = new SelectionResponse()
        .selectionId(selection.id())
        .status(SelectionResponse.StatusEnum.SELECTED)
        .selectedAt(selection.selectedAt())
        .message("La selección se realizó correctamente.");

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(response);
  }

  @ExceptionHandler({
      MethodArgumentNotValidException.class,
      HttpMessageNotReadableException.class
  })
  public ProblemDetail solicitudInvalida() {
    return ProblemDetailFactory.badRequest();
  }

  @ExceptionHandler(
      SeleccionarOfertaUseCase.OfertaYaProcesadaException.class
  )
  public ProblemDetail seleccionRepetida() {
    return ProblemDetailFactory.conflict();
  }

  @ExceptionHandler(
      SeleccionarOfertaUseCase.OfertaNoDisponibleException.class
  )
  public ProblemDetail ofertaNoDisponible() {
    return ProblemDetailFactory.notFound();
  }

  @ExceptionHandler(RuntimeException.class)
  public ProblemDetail errorInterno(RuntimeException ex) {

    log.error("Error inesperado al procesar la selección", ex);

    return ProblemDetailFactory.internalError();
  }

}
