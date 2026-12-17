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
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@Configuration
@EnableWebSecurity
public class OAuth2ResourceServerConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http, Environment environment, JwtAuthenticationConverter authenticationConverter) throws Exception {

    return http.csrf(AbstractHttpConfigurer::disable).formLogin(AbstractHttpConfigurer::disable).httpBasic(AbstractHttpConfigurer::disable)

        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

        .authorizeHttpRequests(auth -> {

          if (environment.matchesProfiles("local","integration")) {
            auth.requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll();
          }

          auth.requestMatchers(HttpMethod.POST,
                  "/api/v1/creditos/consultas/v2").hasRole("credit-user")

              .requestMatchers(HttpMethod.GET, "/api/v1/creditos/ofertas").hasRole("credit-user")

              .requestMatchers(HttpMethod.POST, "/api/v1/creditos/ofertas/selecciones").hasRole("credit-user")

              .requestMatchers(HttpMethod.POST, "/api/v1/creditos/desembolsos").hasRole("credit-user")

              .requestMatchers(HttpMethod.GET, "/api/v1/cuentas/movimientos").hasRole("credit-user")

              .anyRequest().denyAll();
        })

        .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(authenticationConverter)))

        .build();
  }

  @Bean
  public JwtAuthenticationConverter jwtAuthenticationConverter(
      @Value("${app.security.oidc.roles-claim:roles}")
      String rolesClaim,

      @Value("${app.security.oidc.roles-format:ARRAY}")
      String rolesFormat,

      @Value("${app.security.oidc.organization-id:}")
      String organizationId) {

    if (rolesClaim.isBlank()) {
      throw new IllegalArgumentException(
          "OIDC roles claim must not be empty");
    }

    if (!List.of("ARRAY", "ORGANIZATION_MAP").contains(rolesFormat)) {
      throw new IllegalArgumentException(
          "Unsupported OIDC roles format: " + rolesFormat);
    }

    if ("ORGANIZATION_MAP".equals(rolesFormat)
        && organizationId.isBlank()) {
      throw new IllegalArgumentException(
          "OIDC organization ID is required");
    }

    var authenticationConverter = new JwtAuthenticationConverter();

    authenticationConverter.setJwtGrantedAuthoritiesConverter(jwt -> {

      Object claim = jwt.getClaims().get(rolesClaim);

      Stream<String> roles = switch (rolesFormat) {
        case "ARRAY" -> extractArrayRoles(claim);
        case "ORGANIZATION_MAP" ->
            extractOrganizationRoles(claim, organizationId);
        default -> Stream.empty();
      };

      return roles
          .filter(role -> !role.isBlank())
          .distinct()
          .<GrantedAuthority>map(
              role -> new SimpleGrantedAuthority("ROLE_" + role))
          .toList();
    });

    return authenticationConverter;
  }

  private Stream<String> extractArrayRoles(Object claim) {

    if (!(claim instanceof Collection<?> roles)) {
      return Stream.empty();
    }

    if (!roles.stream().allMatch(String.class::isInstance)) {
      return Stream.empty();
    }

    return roles.stream()
        .map(String.class::cast);
  }

  private Stream<String> extractOrganizationRoles(
      Object claim, String organizationId) {

    if (!(claim instanceof Map<?, ?> roles)) {
      return Stream.empty();
    }

    return roles.entrySet().stream()
        .filter(entry -> entry.getKey() instanceof String)
        .filter(entry ->
            entry.getValue() instanceof Map<?, ?> organizations
                && organizations.get(organizationId)
                instanceof String domain
                && !domain.isBlank())
        .map(entry -> (String) entry.getKey());
  }
}