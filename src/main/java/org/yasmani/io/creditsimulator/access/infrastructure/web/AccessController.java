package org.yasmani.io.creditsimulator.access.infrastructure.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yasmani.io.creditsimulator.access.application.GenerarAccessTokenUseCase;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.AccessResponse;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.ConsultarRequest;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.Consultar200Response;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.NoOffersResponse;

import java.net.URI;
import java.time.ZoneOffset;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/creditos/consultas")
public class AccessController {

  private final GenerarAccessTokenUseCase generarAccessToken;

  public AccessController(
      GenerarAccessTokenUseCase generarAccessToken
  ) {
    this.generarAccessToken = generarAccessToken;
  }

  @PostMapping
  @SecurityRequirement(name = "AccessToken")
  public Consultar200Response consultar(
      @Valid @RequestBody ConsultarRequest request
  ) {
    return generarAccessToken.execute(request.getDocumentNumber())
        .<Consultar200Response>map(token ->
            new AccessResponse()
                .accessToken(UUID.fromString(token.value()))
                .expiresAt(token.expiresAt().atOffset(ZoneOffset.UTC))
        )
        .orElseGet(() ->
            new NoOffersResponse()
                .result(NoOffersResponse.ResultEnum.NO_OFFERS_AVAILABLE)
                .message("Por el momento no hay ofertas disponibles.")
        );
  }

  @ExceptionHandler({
      MethodArgumentNotValidException.class,
      HttpMessageNotReadableException.class
  })
  public ProblemDetail documentoInvalido() {
    var problem = ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST,
        "Ingresa un número de documento de 8 dígitos."
    );

    problem.setType(URI.create("/problems/invalid-document-number"));
    problem.setTitle("Documento inválido");
    problem.setProperty("field", "documentNumber");

    return problem;
  }
}