package org.yasmani.io.creditsimulator.shared.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

  public static final String SECURITY_SCHEME = "AccessToken";

  @Bean
  public OpenAPI creditSimulatorOpenAPI() {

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

                El token de acceso tiene una vigencia
                de 180 segundos.

                Los errores siguen el estándar RFC 9457
                (Problem Details for HTTP APIs).
                """))
        .components(new Components()
            .addSecuritySchemes(
                SECURITY_SCHEME,
                new SecurityScheme()
                    .name("X-Access-Token")
                    .type(SecurityScheme.Type.APIKEY)
                    .in(SecurityScheme.In.HEADER)
                    .description("""
                        Token obtenido mediante el endpoint
                        de consulta de ofertas.
                        Vigencia: 180 segundos.
                        """)
            )
            .addSecuritySchemes(
                "OAuth2",
                new SecurityScheme()
                    .type(SecurityScheme.Type.OAUTH2)
                    .flows(new OAuthFlows()
                        .authorizationCode(new OAuthFlow()
                            .authorizationUrl(
                                "http://localhost:8180/realms/credit-simulator/protocol/openid-connect/auth"
                            )
                            .tokenUrl(
                                "http://localhost:8180/realms/credit-simulator/protocol/openid-connect/token"
                            )
                            .scopes(new Scopes()
                                .addString("openid", "OpenID Connect"))
                        )
                    )
            )
        );
  }
}
