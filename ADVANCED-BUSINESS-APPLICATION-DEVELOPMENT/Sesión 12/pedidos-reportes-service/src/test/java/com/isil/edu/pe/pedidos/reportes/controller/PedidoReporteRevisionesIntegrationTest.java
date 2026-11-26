package com.isil.edu.pe.pedidos.reportes.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class PedidoReporteRevisionesIntegrationTest {

  @Autowired
  private WebApplicationContext context;

  @Test
  @DisplayName("Debe listar revisiones exitosamente")
  void debeListarRevisionesExitosamente() throws Exception {
    MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

    mockMvc.perform(get("/api/v1/pedidos/revisiones")
            .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray());
  }

  @Test
  @DisplayName("Debe listar revisiones filtrando por estado PENDIENTE")
  void debeListarRevisionesFiltrandoPorEstadoPendiente() throws Exception {
    MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

    mockMvc.perform(get("/api/v1/pedidos/revisiones")
            .param("estado", "PENDIENTE")
            .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray());
  }

  @Test
  @DisplayName("Debe rechazar estado invalido con 400 Bad Request")
  void debeRechazarEstadoInvalido() throws Exception {
    MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

    mockMvc.perform(get("/api/v1/pedidos/revisiones")
            .param("estado", "DESCONOCIDO")
            .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("Debe retornar estadisticas de revisiones")
  void debeRetornarEstadisticasDeRevisiones() throws Exception {
    MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

    mockMvc.perform(get("/api/v1/pedidos/estadisticas/revisiones")
            .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalPedidos").isNumber())
        .andExpect(jsonPath("$.totalRevisados").isNumber())
        .andExpect(jsonPath("$.totalPendientes").isNumber())
        .andExpect(jsonPath("$.porcentajeRevisado").isNumber());
  }
}
