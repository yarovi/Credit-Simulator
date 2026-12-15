package org.yasmani.io.creditsimulator.access.infrastructure.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.yasmani.io.creditsimulator.credit.application.usecase.ConsultarElegibilidadUseCase;
import org.yasmani.io.creditsimulator.credit.domain.model.EligibilityResult;
import org.yasmani.io.creditsimulator.customer.application.usecase.ResolveCustomerIdentityUseCase;
import org.yasmani.io.creditsimulator.shared.infrastructure.config.OAuth2ResourceServerConfig;
import java.util.Optional;
import java.util.UUID;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccessController.class)
@ActiveProfiles("test")
@Import(OAuth2ResourceServerConfig.class)
class AccessControllerTest {
  private static final String PATH = "/api/v1/creditos/consultas/v2";
  private static final String ISSUER = "https://issuer.example";
  private static final UUID CUSTOMER = UUID.randomUUID();
  @Autowired MockMvc mvc;
  @MockitoBean ConsultarElegibilidadUseCase eligibility;
  @MockitoBean ResolveCustomerIdentityUseCase identity;
  @MockitoBean JwtDecoder decoder;
  private RequestPostProcessor authenticated() {
    return jwt().jwt(j -> j.issuer(ISSUER).subject("ana"))
        .authorities(new SimpleGrantedAuthority("ROLE_credit-user"));
  }
  @Test void eligible() throws Exception {
    when(identity.execute(ISSUER, "ana")).thenReturn(Optional.of(CUSTOMER));
    when(eligibility.execute(CUSTOMER)).thenReturn(Optional.of(new EligibilityResult(CUSTOMER, true, 3)));
    mvc.perform(post(PATH).with(authenticated())).andExpect(status().isOk())
        .andExpect(jsonPath("$.result").value("OFFERS_AVAILABLE"))
        .andExpect(jsonPath("$.accessToken").doesNotExist());
  }
  @Test void noOffers() throws Exception {
    when(identity.execute(ISSUER, "ana")).thenReturn(Optional.of(CUSTOMER));
    when(eligibility.execute(CUSTOMER)).thenReturn(Optional.of(new EligibilityResult(CUSTOMER, false, 0)));
    mvc.perform(post(PATH).with(authenticated())).andExpect(status().isOk())
        .andExpect(jsonPath("$.result").value("NO_OFFERS_AVAILABLE"));
  }
  @Test void unlinked() throws Exception {
    when(identity.execute(ISSUER, "ana")).thenReturn(Optional.empty());
    mvc.perform(post(PATH).with(authenticated())).andExpect(status().isForbidden());
    verifyNoInteractions(eligibility);
  }
  @Test void noJwt() throws Exception {
    mvc.perform(post(PATH)).andExpect(status().isUnauthorized());
    verifyNoInteractions(identity, eligibility);
  }
  @Test void noRole() throws Exception {
    mvc.perform(post(PATH).with(jwt())).andExpect(status().isForbidden());
    verifyNoInteractions(identity, eligibility);
  }
  @Test void oldRouteDenied() throws Exception {
    mvc.perform(post("/api/v1/creditos/consultas").with(authenticated())).andExpect(status().isForbidden());
    verifyNoInteractions(identity, eligibility);
  }
}
