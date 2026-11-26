package com.isil.edu.pe.spedidos.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteNoDisponibleException;
import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticasRevisionesResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class SupervisionPedidosControllerTest {

  private MockMvc mockMvc;

  @Autowired
  private WebApplicationContext context;

  @MockitoBean
  private PedidoRevisionService pedidoRevisionService;

  @MockitoBean
  private PedidoReporteClient pedidoReporteClient;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context)
        .apply(springSecurity())
        .build();
  }

  @Test
  @DisplayName("Cargar vista de supervision con modelo de datos y servicio disponible")
  void debeCargarVistaSupervisionConModeloParaOperador() throws Exception {
    PedidoRevisionResponse pedido = new PedidoRevisionResponse(
        1L, "Juan Lopez", "LAP-001", "Laptop Lenovo",
        new BigDecimal("2500.00"), 1, new BigDecimal("2500.00"),
        LocalDateTime.now(), false, null, null);

    when(pedidoReporteClient.listarRevisiones("ALL")).thenReturn(List.of(pedido));
    when(pedidoReporteClient.obtenerEstadisticasRevisiones())
        .thenReturn(new EstadisticasRevisionesResponse(1L, 0L, 1L, 0.0));

    mockMvc.perform(get("/supervision/pedidos")
            .with(user("operador").roles("OPERADOR")))
        .andExpect(status().isOk())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attributeExists("pedidos", "estadisticas", "servicioDisponible"));
  }

  @Test
  @DisplayName("Manejo controlado de indisponibilidad remota sin mostrar traza tecnica")
  void debeManejarIndisponibilidadDelServicioRemotoControladamente() throws Exception {
    when(pedidoReporteClient.listarRevisiones(anyString()))
        .thenThrow(new PedidoReporteNoDisponibleException("Conexion rechazada en puerto 8083", null));

    mockMvc.perform(get("/supervision/pedidos")
            .with(user("operador").roles("OPERADOR")))
        .andExpect(status().isOk())
        .andExpect(view().name("supervision-pedidos"))
        .andExpect(model().attribute("servicioDisponible", false))
        .andExpect(model().attributeExists("mensajeAdvertencia", "pedidos", "estadisticas"));
  }

  @Test
  @DisplayName("Procesar revision exitosa con Post/Redirect/Get y mensaje flash")
  void debeProcesarRevisionPostYRedirigirConMensajeExito() throws Exception {
    mockMvc.perform(post("/supervision/pedidos/1/revisar")
            .with(user("operador").roles("OPERADOR"))
            .with(csrf())
            .param("observacion", "Pedido conforme"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/supervision/pedidos"))
        .andExpect(flash().attributeExists("mensajeExito"));

    verify(pedidoRevisionService).registrarRevision(1L, "Pedido conforme");
  }

  @Test
  @DisplayName("Capturar excepcion de negocio y redirigir con mensaje flash de error")
  void debeCapturarErrorDeNegocioYRedirigirConMensajeError() throws Exception {
    doThrow(new PedidoException("El pedido con ID 1 ya ha sido revisado anteriormente."))
        .when(pedidoRevisionService).registrarRevision(anyLong(), anyString());

    mockMvc.perform(post("/supervision/pedidos/1/revisar")
            .with(user("operador").roles("OPERADOR"))
            .with(csrf())
            .param("observacion", "Segunda revision"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/supervision/pedidos"))
        .andExpect(flash().attribute("mensajeError", "El pedido con ID 1 ya ha sido revisado anteriormente."));
  }
}
