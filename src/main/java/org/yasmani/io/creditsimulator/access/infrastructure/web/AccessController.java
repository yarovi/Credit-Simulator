package org.yasmani.io.creditsimulator.access.infrastructure.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.yasmani.io.creditsimulator.access.application.GenerarAccessTokenUseCase;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.AccessResponse;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.ConsultarRequest;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.Consultar200Response;
import org.yasmani.io.creditsimulator.access.infrastructure.web.dto.NoOffersResponse;
import org.yasmani.io.creditsimulator.customer.application.usecase.ResolveCustomerIdentityUseCase;

import java.net.URI;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.yasmani.io.creditsimulator.access.domain.AccessToken;


@RestController
@RequestMapping("/api/v1/creditos/consultas")
public class AccessController {

  private final GenerarAccessTokenUseCase generarAccessToken;
  private final ResolveCustomerIdentityUseCase resolveCustomerIdentity;



  public AccessController(
      GenerarAccessTokenUseCase generarAccessToken, ResolveCustomerIdentityUseCase resolveCustomerIdentity
  ) {
    this.generarAccessToken = generarAccessToken;
    this.resolveCustomerIdentity = resolveCustomerIdentity;
  }

  @PostMapping
  @SecurityRequirement(name = "OAuth2")
  public Consultar200Response consultar(
      @Valid @RequestBody ConsultarRequest request
  ) {
    return construirRespuesta(
        generarAccessToken.execute(request.getDocumentNumber())
    );
  }

  @PostMapping("/v2")
  @SecurityRequirement(name = "OAuth2")
  public Consultar200Response consultar(
      @AuthenticationPrincipal Jwt jwt
  ) {
    UUID customerId = resolveCustomerIdentity
        .execute(
            jwt.getClaimAsString("iss"),
            jwt.getSubject()
        )
        .orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN));

    return construirRespuesta(
        generarAccessToken.execute(customerId)
    );
  }

  private Consultar200Response construirRespuesta(
      Optional<AccessToken> accessToken
  ) {
    return accessToken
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