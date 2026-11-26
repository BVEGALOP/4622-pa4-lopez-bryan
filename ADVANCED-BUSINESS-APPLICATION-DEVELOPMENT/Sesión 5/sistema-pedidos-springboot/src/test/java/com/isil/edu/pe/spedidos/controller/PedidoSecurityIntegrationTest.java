package com.isil.edu.pe.spedidos.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class PedidoSecurityIntegrationTest {

  private MockMvc mockMvc;

  @Autowired
  private WebApplicationContext context;

  @MockitoBean
  private PedidoReporteClient pedidoReporteClient;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();
  }

  @Test
  @DisplayName("Redirect anonymous user to login when accessing orders page")
  void redirectAnonymousUserToLoginWhenAccessingOrdersPage() throws Exception {
    ResultActions response = mockMvc.perform(get("/pedidos"));
    response.andExpect(status().is3xxRedirection());
  }

  @Test
  @DisplayName("Reject PedidoController POST when CONSULTA role submits valid CSRF")
  void rejectPedidoControllerPostWhenConsultaRoleSubmitsValidCsrf() throws Exception {
    ResultActions response = mockMvc.perform(post("/pedidos")
        .with(user("consulta").roles("CONSULTA"))
        .with(csrf())
        .param("cliente", "Ana")
        .param("productoCodigo", "P001")
        .param("cantidad", "1"));
    response.andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("Reject PedidoController POST when OPERADOR role omits CSRF token")
  void rejectPedidoControllerPostWhenOperadorRoleOmitsCsrfToken() throws Exception {
    ResultActions response = mockMvc.perform(post("/pedidos")
        .with(user("operador").roles("OPERADOR"))
        .param("cliente", "Ana")
        .param("productoCodigo", "P001")
        .param("cantidad", "1"));
    response.andExpect(status().isForbidden());
  }

  @Test
  @DisplayName("Allow CONSULTA role to access supervision page")
  void allowConsultaRoleToAccessSupervisionPage() throws Exception {
    ResultActions response = mockMvc.perform(get("/supervision/pedidos")
        .with(user("consulta").roles("CONSULTA")));
    response.andExpect(status().isOk());
  }

  @Test
  @DisplayName("Reject Supervision POST when CONSULTA role submits valid CSRF")
  void rejectSupervisionPostWhenConsultaRoleSubmitsValidCsrf() throws Exception {
    ResultActions response = mockMvc.perform(post("/supervision/pedidos/1/revisar")
        .with(user("consulta").roles("CONSULTA"))
        .with(csrf())
        .param("observacion", "Observación de prueba"));
    response.andExpect(status().isForbidden());
  }
}
