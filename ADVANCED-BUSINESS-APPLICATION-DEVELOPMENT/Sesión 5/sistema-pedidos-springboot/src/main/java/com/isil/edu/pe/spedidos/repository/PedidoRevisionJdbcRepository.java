package com.isil.edu.pe.spedidos.repository;

import java.util.Optional;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PedidoRevisionJdbcRepository {

  private final JdbcTemplate jdbcTemplate;

  public PedidoRevisionJdbcRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public boolean existePorId(long pedidoId) {
    String sql = "SELECT COUNT(*) FROM pedido WHERE id = ?";
    Integer count = jdbcTemplate.queryForObject(sql, Integer.class, pedidoId);
    return count != null && count > 0;
  }

  public boolean estaRevisado(long pedidoId) {
    String sql = "SELECT revisado FROM pedido WHERE id = ?";
    try {
      Boolean revisado = jdbcTemplate.queryForObject(sql, Boolean.class, pedidoId);
      return Boolean.TRUE.equals(revisado);
    } catch (EmptyResultDataAccessException e) {
      return false;
    }
  }

  public int marcarComoRevisado(long pedidoId) {
    String sql = "UPDATE pedido SET revisado = true WHERE id = ? AND (revisado = false OR revisado IS NULL)";
    return jdbcTemplate.update(sql, pedidoId);
  }

  public int insertarRevision(long pedidoId, String observacion) {
    String sql = "INSERT INTO pedido_revision (pedido_id, observacion, fecha_revision) VALUES (?, ?, CURRENT_TIMESTAMP)";
    return jdbcTemplate.update(sql, pedidoId, observacion);
  }

  public int contarRevisionesPorPedidoId(long pedidoId) {
    String sql = "SELECT COUNT(*) FROM pedido_revision WHERE pedido_id = ?";
    Integer count = jdbcTemplate.queryForObject(sql, Integer.class, pedidoId);
    return count != null ? count : 0;
  }
}
