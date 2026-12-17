package org.yasmani.io.creditsimulator.shared.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;


@Configuration
@Profile({"local", "integration"})
public class OpenApiConfig {

  public static final String SECURITY_SCHEME = "OAuth2";

  @Bean
  public OpenAPI creditSimulatorOpenAPI(
      @Value("${app.security.oidc.authorization-uri}") String authorizationUri,
      @Value("${app.security.oidc.token-uri}") String tokenUri,
      @Value("${app.security.oidc.audience-scope:}") String audienceScope) {

    var scopes = new Scopes()
        .addString("openid", "OpenID Connect");

    if (!audienceScope.isBlank()) {
      scopes.addString(audienceScope, "Project audience");
    }

    return new OpenAPI()
        .info(new Info()
            .title("Credit Simulator API")
            .version("1.0.0")
            .description("""
                API REST para la simulación de créditos.

                Implementada mediante arquitectura hexagonal,
                Domain-Driven Design (DDD) y monolito modular.

                Flujo funcional:

                1. Consulta de disponibilidad de ofertas.
                2. Recuperación de ofertas vigentes.
                3. Selección de una oferta de crédito.
                4. Evaluación de riesgo y desembolso.

                Autenticación federada mediante OAuth2.

                Los errores siguen el estándar RFC 9457
                (Problem Details for HTTP APIs).
                """))
        .components(new Components()
            .addSecuritySchemes(
                SECURITY_SCHEME,
                new SecurityScheme()
                    .type(SecurityScheme.Type.OAUTH2)
                    .flows(new OAuthFlows()
                        .authorizationCode(new OAuthFlow()
                            .authorizationUrl(authorizationUri)
                            .tokenUrl(tokenUri)
                            .scopes(scopes)
                        )
                    )
            )
        );
  }
}
