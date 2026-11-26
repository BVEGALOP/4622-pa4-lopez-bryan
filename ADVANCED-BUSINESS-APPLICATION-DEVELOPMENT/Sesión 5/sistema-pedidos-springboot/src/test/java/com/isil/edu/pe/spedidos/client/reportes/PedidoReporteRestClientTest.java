package com.isil.edu.pe.spedidos.client.reportes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.isil.edu.pe.spedidos.client.reportes.dto.EstadisticasRevisionesResponse;
import com.isil.edu.pe.spedidos.client.reportes.dto.PedidoRevisionResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PedidoReporteRestClientTest {

  private static final String BASE_URL = "http://localhost:8083/pedidos-reportes-service/api/v1/pedidos";

  private MockRestServiceServer mockServer;
  private PedidoReporteRestClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    mockServer = MockRestServiceServer.bindTo(builder).build();
    client = new PedidoReporteRestClient(builder.build(), BASE_URL);
  }

  @Test
  @DisplayName("Cliente HTTP: listar revisiones exitosamente")
  void debeListarRevisionesExitosamente() {
    String json = """
        [
          {
            "id": 1,
            "cliente": "Ana Torres",
            "productoCodigo": "LAP-001",
            "productoNombre": "Laptop Lenovo",
            "precioUnitario": 2500.00,
            "cantidad": 1,
            "total": 2500.00,
            "fecha": "2026-11-26T10:00:00",
            "revisado": true,
            "observacion": "Conforme",
            "fechaRevision": "2026-11-26T11:00:00"
          }
        ]
        """;

    mockServer.expect(requestTo(BASE_URL + "/revisiones"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

    List<PedidoRevisionResponse> resultado = client.listarRevisiones("ALL");

    assertNotNull(resultado);
    assertEquals(1, resultado.size());
    assertEquals("Ana Torres", resultado.get(0).cliente());
    assertEquals(true, resultado.get(0).revisado());
    mockServer.verify();
  }

  @Test
  @DisplayName("Cliente HTTP: obtener estadisticas de revisiones exitosamente")
  void debeObtenerEstadisticasRevisionesExitosamente() {
    String json = """
        {
          "totalPedidos": 10,
          "totalRevisados": 4,
          "totalPendientes": 6,
          "porcentajeRevisado": 40.0
        }
        """;

    mockServer.expect(requestTo(BASE_URL + "/estadisticas/revisiones"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

    EstadisticasRevisionesResponse estadisticas = client.obtenerEstadisticasRevisiones();

    assertNotNull(estadisticas);
    assertEquals(10, estadisticas.totalPedidos());
    assertEquals(4, estadisticas.totalRevisados());
    assertEquals(6, estadisticas.totalPendientes());
    assertEquals(40.0, estadisticas.porcentajeRevisado());
    mockServer.verify();
  }

  @Test
  @DisplayName("Cliente HTTP: traducir error 5xx a PedidoReporteNoDisponibleException")
  void debeTraducirError5xxAExcepcionNoDisponible() {
    mockServer.expect(requestTo(BASE_URL + "/estadisticas/revisiones"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withServerError());

    assertThrows(PedidoReporteNoDisponibleException.class, () ->
        client.obtenerEstadisticasRevisiones());
    mockServer.verify();
  }
}
