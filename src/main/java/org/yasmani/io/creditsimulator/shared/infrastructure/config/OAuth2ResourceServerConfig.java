package org.yasmani.io.creditsimulator.shared.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class OAuth2ResourceServerConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      Environment environment,
      JwtAuthenticationConverter authenticationConverter
  ) throws Exception {

    return http
        .csrf(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)

        .sessionManagement(session -> session
            .sessionCreationPolicy(
                SessionCreationPolicy.STATELESS))

        .authorizeHttpRequests(auth -> {

          if (environment.matchesProfiles("local")) {
            auth.requestMatchers(
                HttpMethod.GET,
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs",
                "/v3/api-docs/**",
                "/v3/api-docs.yaml"
            ).permitAll();
          }

          auth.requestMatchers(
                  HttpMethod.POST,
                  "/api/v1/creditos/consultas"
              ).hasRole("credit-user")

              .requestMatchers(
                  HttpMethod.GET,
                  "/api/v1/creditos/ofertas"
              ).hasRole("credit-user")

              .requestMatchers(
                  HttpMethod.POST,
                  "/api/v1/creditos/ofertas/selecciones"
              ).hasRole("credit-user")

              .requestMatchers(
                  HttpMethod.POST,
                  "/api/v1/creditos/desembolsos"
              ).hasRole("credit-user")

              .anyRequest().denyAll();
        })

        .oauth2ResourceServer(oauth2 -> oauth2
            .jwt(jwt -> jwt.jwtAuthenticationConverter(
                authenticationConverter)))

        .build();
  }

  @Bean
  public JwtAuthenticationConverter jwtAuthenticationConverter() {

    var authoritiesConverter =
        new JwtGrantedAuthoritiesConverter();

    authoritiesConverter.setAuthoritiesClaimName("roles");
    authoritiesConverter.setAuthorityPrefix("ROLE_");

    var authenticationConverter =
        new JwtAuthenticationConverter();

    authenticationConverter.setJwtGrantedAuthoritiesConverter(
        authoritiesConverter);

    return authenticationConverter;
  }
}