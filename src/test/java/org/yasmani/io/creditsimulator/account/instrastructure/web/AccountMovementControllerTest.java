package org.yasmani.io.creditsimulator.account.instrastructure.web;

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
import org.yasmani.io.creditsimulator.account.application.usecase.ConsultarMovimientosUseCase;
import org.yasmani.io.creditsimulator.account.infrastructure.web.AccountMovementController;
import org.yasmani.io.creditsimulator.customer.application.usecase.ResolveCustomerIdentityUseCase;
import org.yasmani.io.creditsimulator.shared.infrastructure.config.OAuth2ResourceServerConfig;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccountMovementController.class)
@ActiveProfiles("test")
@Import(OAuth2ResourceServerConfig.class)
class AccountMovementControllerTest {
  static final String PATH = "/api/v1/cuentas/movimientos";
  static final String ISSUER = "https://issuer.example";
  static final UUID CUSTOMER = UUID.randomUUID();
  @Autowired MockMvc mvc;
  @MockitoBean ResolveCustomerIdentityUseCase identity;
  @MockitoBean ConsultarMovimientosUseCase movements;
  @MockitoBean JwtDecoder decoder;
  RequestPostProcessor authenticated() { return jwt().jwt(j -> j.issuer(ISSUER).subject("ana"))
      .authorities(new SimpleGrantedAuthority("ROLE_credit-user")); }
  @Test void empty() throws Exception {
    when(identity.execute(ISSUER,"ana")).thenReturn(Optional.of(CUSTOMER));
    when(movements.execute(CUSTOMER,null)).thenReturn(List.of());
    mvc.perform(get(PATH).with(authenticated())).andExpect(status().isOk()).andExpect(content().json("[]"));
  }
  @Test void foreignAccount() throws Exception {
    var account = UUID.randomUUID();
    when(identity.execute(ISSUER,"ana")).thenReturn(Optional.of(CUSTOMER));
    when(movements.execute(CUSTOMER,account)).thenThrow(new ConsultarMovimientosUseCase.CuentaNoDisponibleException());
    mvc.perform(get(PATH).param("accountId",account.toString()).with(authenticated())).andExpect(status().isNotFound());
  }
  @Test void noJwt() throws Exception { mvc.perform(get(PATH)).andExpect(status().isUnauthorized()); verifyNoInteractions(identity,movements); }
  @Test void noRole() throws Exception { mvc.perform(get(PATH).with(jwt())).andExpect(status().isForbidden()); verifyNoInteractions(identity,movements); }
  @Test void unlinked() throws Exception {
    when(identity.execute(ISSUER,"ana")).thenReturn(Optional.empty());
    mvc.perform(get(PATH).with(authenticated())).andExpect(status().isForbidden()); verifyNoInteractions(movements);
  }
}
