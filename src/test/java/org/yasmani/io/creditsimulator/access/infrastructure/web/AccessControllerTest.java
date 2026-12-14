package org.yasmani.io.creditsimulator.access.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.yasmani.io.creditsimulator.access.application.GenerarAccessTokenUseCase;
import org.yasmani.io.creditsimulator.credit.application.usecase.ConsultarElegibilidadUseCase;
import org.yasmani.io.creditsimulator.credit.domain.model.EligibilityResult;
import org.yasmani.io.creditsimulator.shared.infrastructure.config.OAuth2ResourceServerConfig;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.springframework.security.test.web.servlet.request
    .SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(AccessController.class)
@ActiveProfiles("web-test")
@Import({OAuth2ResourceServerConfig.class, GenerarAccessTokenUseCase.class})
class AccessControllerTest {

  @Autowired
  private MockMvc mvc;
  @Autowired
  private JsonMapper json;
  @Autowired
  private GenerarAccessTokenUseCase tokens;
  @MockitoBean
  private ConsultarElegibilidadUseCase eligibility;

  @MockitoBean
  private JwtDecoder jwtDecoder;

  @Test
  void returnsOnlyTheUsableTokenAndItsExpiryForAnEligibleCustomer() throws Exception {
    UUID customerId = UUID.randomUUID();
    when(eligibility.execute("70000001"))
        .thenReturn(Optional.of(new EligibilityResult(customerId, true, 3)));

    Instant requestedAt = Instant.now();
    String body = consult("{\"documentNumber\":\"70000001\"}")
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

    var response = json.readTree(body);
    assertThat(response.propertyNames()).containsExactlyInAnyOrder("accessToken", "expiresAt");
    assertThat(tokens.validate(response.get("accessToken").asString())).contains(customerId);
    assertThat(Instant.parse(response.get("expiresAt").asString()))
        .isBetween(requestedAt.plusSeconds(180), Instant.now().plusSeconds(180));
  }

  @Test
  void returnsTheSamePublicResponseForAnUnknownCustomerAndOneWithoutOffers() throws Exception {
    when(eligibility.execute("99999999")).thenReturn(Optional.empty());
    when(eligibility.execute("70000003"))
        .thenReturn(Optional.of(new EligibilityResult(UUID.randomUUID(), false, 0)));

    String expected = """
        {"result":"NO_OFFERS_AVAILABLE","message":"Por el momento no hay ofertas disponibles."}
        """;
    for (String document : new String[]{"99999999", "70000003"}) {
      consult("{\"documentNumber\":\"" + document + "\"}")
          .andExpect(status().isOk())
          .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
          .andExpect(content().json(expected, JsonCompareMode.STRICT));
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "{}", "{\"documentNumber\":null}", "{\"documentNumber\":\"\"}",
      "{\"documentNumber\":\"7000000\"}", "{\"documentNumber\":\"700000001\"}",
      "{\"documentNumber\":\"A0000001\"}", "{", ""
  })
  void invalidInputReturnsAFieldErrorBeforeLookingUpTheCustomer(String body) throws Exception {
    consult(body)
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("/problems/invalid-document-number"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.field").value("documentNumber"));
    verifyNoInteractions(eligibility);
  }

  private ResultActions consult(String body) throws Exception {
    return mvc.perform(post("/api/v1/creditos/consultas")
        .with(authenticatedCustomer())
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON)
        .content(body));
  }

  private RequestPostProcessor authenticatedCustomer() {
    return jwt()
        .jwt(token -> token.subject(
            "edf0535b-a97c-414d-bb04-66c92873e8b3"))
        .authorities(
            new SimpleGrantedAuthority("ROLE_credit-user"));
  }

  @Test
  void shouldRejectUnauthenticatedCustomer() throws Exception {

    mvc.perform(
            post("/api/v1/creditos/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"documentNumber":"70000001"}
                    """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectCustomerWithoutRequiredRole() throws Exception {

    mvc.perform(
            post("/api/v1/creditos/consultas")
                .with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_external")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"documentNumber":"70000001"}
                    """))
        .andExpect(status().isForbidden());
  }


}
