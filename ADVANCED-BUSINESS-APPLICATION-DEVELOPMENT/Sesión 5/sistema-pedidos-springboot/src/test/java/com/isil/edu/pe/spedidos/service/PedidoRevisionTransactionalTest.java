package com.isil.edu.pe.spedidos.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isil.edu.pe.spedidos.entity.Pedido;
import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.repository.PedidoRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class PedidoRevisionTransactionalTest {

  @Autowired
  private PedidoRevisionService pedidoRevisionService;

  @Autowired
  private PedidoRepository pedidoRepository;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void setUp() {
    jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS pedido_revision (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            pedido_id BIGINT NOT NULL,
            observacion VARCHAR(500) NOT NULL,
            fecha_revision TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id)
        )
        """);

    jdbcTemplate.execute("DELETE FROM pedido_revision");
    pedidoRepository.deleteAll();
  }

  @Test
  @DisplayName("Commit transaccional: una revision valida actualiza el pedido y registra pedido_revision")
  void debeConfirmarCommitTransaccionalAlRevisarPedidoValido() {
    Pedido pedidoGuardado = pedidoRepository.save(new Pedido("Carlos Ramirez", "LAP-001", "Laptop Lenovo",
        new BigDecimal("2500.00"), 1, new BigDecimal("2500.00"), LocalDateTime.now(), false));
    Long pedidoId = pedidoGuardado.getId();

    pedidoRevisionService.registrarRevision(pedidoId, "Control de calidad aprobado y verificado");

    Pedido pedidoActualizado = pedidoRepository.findById(pedidoId).orElseThrow();
    assertTrue(pedidoActualizado.isRevisado());

    Map<String, Object> revision = jdbcTemplate.queryForMap(
        "SELECT pedido_id, observacion, fecha_revision FROM pedido_revision WHERE pedido_id = ?", pedidoId);
    assertEquals(pedidoId, ((Number) revision.get("pedido_id")).longValue());
    assertEquals("Control de calidad aprobado y verificado", revision.get("observacion"));
    assertNotNull(revision.get("fecha_revision"));
  }

  @Test
  @DisplayName("Rollback de integracion: fallo en segunda escritura revierte actualizacion del pedido")
  void debeEjecutarRollbackCompletoCuandoFallaLaSegundaEscritura() {
    Pedido pedidoGuardado = pedidoRepository.save(new Pedido("Maria Lopez", "MOU-001", "Mouse Inalambrico",
        new BigDecimal("50.00"), 2, new BigDecimal("100.00"), LocalDateTime.now(), false));
    Long pedidoId = pedidoGuardado.getId();

    jdbcTemplate.update(
        "INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision) VALUES (?, ?, CURRENT_TIMESTAMP)",
        pedidoId, "Revision previa para forzar conflicto de clave unica");

    assertThrows(DataIntegrityViolationException.class, () ->
        pedidoRevisionService.registrarRevision(pedidoId, "Nueva observacion que debe fallar"));

    Pedido pedidoTrasFallo = pedidoRepository.findById(pedidoId).orElseThrow();
    assertFalse(pedidoTrasFallo.isRevisado());
  }

  @Test
  @DisplayName("Validacion y rechazo de revision duplicada sobre pedido ya revisado")
  void debeRechazarRevisionDuplicada() {
    Pedido pedidoGuardado = pedidoRepository.save(new Pedido("Pedro Gomez", "TEC-001", "Teclado Mecanico",
        new BigDecimal("120.00"), 1, new BigDecimal("120.00"), LocalDateTime.now(), false));
    Long pedidoId = pedidoGuardado.getId();

    pedidoRevisionService.registrarRevision(pedidoId, "Primera revision exitosa");

    PedidoException error = assertThrows(PedidoException.class, () ->
        pedidoRevisionService.registrarRevision(pedidoId, "Segunda revision no permitida"));
    assertTrue(error.getMessage().contains("ya ha sido revisado anteriormente"));

    Integer conteo = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?", Integer.class, pedidoId);
    assertEquals(1, conteo);
  }

  @Test
  @DisplayName("Validacion: rechazar ID menor o igual a cero")
  void debeRechazarIdInvalido() {
    PedidoException error = assertThrows(PedidoException.class, () ->
        pedidoRevisionService.registrarRevision(0, "Observacion valida"));
    assertEquals("El ID del pedido debe ser mayor a cero.", error.getMessage());
  }

  @Test
  @DisplayName("Validacion: rechazar observacion vacia")
  void debeRechazarObservacionVacia() {
    Pedido pedidoGuardado = pedidoRepository.save(new Pedido("Rosa Diaz", "MON-001", "Monitor Dell",
        new BigDecimal("1200.00"), 1, new BigDecimal("1200.00"), LocalDateTime.now(), false));
    Long pedidoId = pedidoGuardado.getId();

    PedidoException error = assertThrows(PedidoException.class, () ->
        pedidoRevisionService.registrarRevision(pedidoId, "   "));
    assertEquals("La observación no puede estar vacía.", error.getMessage());
  }

  @Test
  @DisplayName("Validacion: rechazar pedido inexistente")
  void debeRechazarPedidoInexistente() {
    PedidoException error = assertThrows(PedidoException.class, () ->
        pedidoRevisionService.registrarRevision(99999L, "Observacion sobre pedido inexistente"));
    assertEquals("No se encontró el pedido con ID: 99999", error.getMessage());
  }
}
