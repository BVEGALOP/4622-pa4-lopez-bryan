package com.isil.edu.pe.pedidos.reportes.repository;

import com.isil.edu.pe.pedidos.reportes.repository.mapper.PedidoRowMapper;
import com.isil.edu.pe.pedidos.reportes.repository.projection.ProductoVendidoProjection;
import com.isil.edu.pe.pedidos.reportes.repository.projection.ResumenPedidosProjection;
import com.isil.edu.pe.pedidos.reportes.service.domain.EstadisticasRevisiones;
import com.isil.edu.pe.pedidos.reportes.service.domain.Pedido;
import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PedidoReporteJdbcRepository {

  private static final String COLUMNAS_PEDIDO = """
      id,
      cliente,
      producto_codigo,
      producto_nombre,
      precio_unitario,
      cantidad,
      total,
      fecha
      """;

  private final JdbcTemplate jdbcTemplate;
  private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
  private final PedidoRowMapper pedidoRowMapper;

  public PedidoReporteJdbcRepository(JdbcTemplate jdbcTemplate,
      NamedParameterJdbcTemplate namedParameterJdbcTemplate,
      PedidoRowMapper pedidoRowMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    this.pedidoRowMapper = pedidoRowMapper;
  }

  public Optional<Pedido> buscarPorId(long id) {
    String sql = "SELECT " + COLUMNAS_PEDIDO + " FROM pedido WHERE id = ?";
    return jdbcTemplate.query(sql, pedidoRowMapper, id)
        .stream()
        .findFirst();
  }

  public List<Pedido> listarTodos() {
    String sql = "SELECT " + COLUMNAS_PEDIDO + " FROM pedido ORDER BY id DESC";
    return jdbcTemplate.query(sql, pedidoRowMapper);
  }

  public ResumenPedidosProjection obtenerResumen() {
    String sql = """
        SELECT
            COUNT(*) AS total_pedidos,
            COALESCE(SUM(cantidad), 0) AS total_unidades,
            COALESCE(SUM(total), 0) AS importe_acumulado,
            COALESCE(AVG(total), 0) AS ticket_promedio
        FROM pedido
        """;

    return jdbcTemplate.queryForObject(
        sql,
        (rs, rowNum) ->
            new ResumenPedidosProjection(
                rs.getLong("total_pedidos"),
                rs.getLong("total_unidades"),
                valorMonetario(rs.getBigDecimal("importe_acumulado")),
                valorMonetario(rs.getBigDecimal("ticket_promedio"))
            )
    );
  }

  public List<Pedido> buscarPorCliente(String cliente) {
    String sql = """
        SELECT %s
        FROM pedido
        WHERE LOWER(cliente) LIKE LOWER(:cliente)
        ORDER BY id DESC
        """.formatted(COLUMNAS_PEDIDO);

    Map<String, Object> parametros = Map.of(
        "cliente",
        "%" + cliente.trim() + "%"
    );

    return namedParameterJdbcTemplate.query(
        sql,
        parametros,
        pedidoRowMapper
    );
  }

  public List<ProductoVendidoProjection> listarProductosMasVendidos() {
    String sql = """
        SELECT
            producto_codigo,
            producto_nombre,
            COUNT(*) AS total_pedidos,
            SUM(cantidad) AS total_unidades,
            SUM(total) AS importe_acumulado
        FROM pedido
        GROUP BY
            producto_codigo,
            producto_nombre
        ORDER BY
            total_unidades DESC,
            importe_acumulado DESC
        """;

    return jdbcTemplate.query(
        sql,
        (rs, rowNum) ->
            new ProductoVendidoProjection(
                rs.getString("producto_codigo"),
                rs.getString("producto_nombre"),
                rs.getLong("total_pedidos"),
                rs.getLong("total_unidades"),
                valorMonetario(rs.getBigDecimal("importe_acumulado"))
            )
    );
  }

  public List<PedidoRevision> listarRevisiones(String estado) {
    StringBuilder sql = new StringBuilder("""
        SELECT
            p.id,
            p.cliente,
            p.producto_codigo,
            p.producto_nombre,
            p.precio_unitario,
            p.cantidad,
            p.total,
            p.fecha,
            COALESCE(p.revisado, false) AS revisado,
            pr.observacion,
            pr.fecha_revision
        FROM pedido p
        LEFT JOIN pedido_revision pr ON p.id = pr.pedido_id
        """);

    RowMapper<PedidoRevision> mapper = (rs, rowNum) -> new PedidoRevision(
        rs.getLong("id"),
        rs.getString("cliente"),
        rs.getString("producto_codigo"),
        rs.getString("producto_nombre"),
        rs.getBigDecimal("precio_unitario"),
        rs.getInt("cantidad"),
        rs.getBigDecimal("total"),
        rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toLocalDateTime() : null,
        rs.getBoolean("revisado"),
        rs.getString("observacion"),
        rs.getTimestamp("fecha_revision") != null ? rs.getTimestamp("fecha_revision").toLocalDateTime() : null
    );

    if (estado != null && !estado.isBlank() && !estado.equalsIgnoreCase("ALL")) {
      String trimmed = estado.trim().toUpperCase();
      if ("PENDIENTE".equals(trimmed)) {
        sql.append(" WHERE (p.revisado = ? OR p.revisado IS NULL) ORDER BY p.id DESC");
        return jdbcTemplate.query(sql.toString(), mapper, false);
      } else if ("REVISADO".equals(trimmed)) {
        sql.append(" WHERE p.revisado = ? ORDER BY p.id DESC");
        return jdbcTemplate.query(sql.toString(), mapper, true);
      } else {
        throw new IllegalArgumentException("Estado no valido: debe ser PENDIENTE o REVISADO");
      }
    }

    sql.append(" ORDER BY p.id DESC");
    return jdbcTemplate.query(sql.toString(), mapper);
  }

  public EstadisticasRevisiones obtenerEstadisticasRevisiones() {
    String sql = """
        SELECT
            COUNT(*) AS total_pedidos,
            COALESCE(SUM(CASE WHEN revisado = 1 THEN 1 ELSE 0 END), 0) AS total_revisados,
            COALESCE(SUM(CASE WHEN revisado = 0 OR revisado IS NULL THEN 1 ELSE 0 END), 0) AS total_pendientes
        FROM pedido
        """;

    return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
      long totalPedidos = rs.getLong("total_pedidos");
      long totalRevisados = rs.getLong("total_revisados");
      long totalPendientes = rs.getLong("total_pendientes");
      double porcentaje = totalPedidos > 0
          ? BigDecimal.valueOf((double) totalRevisados * 100.0 / totalPedidos).setScale(2, RoundingMode.HALF_UP).doubleValue()
          : 0.0;
      return new EstadisticasRevisiones(totalPedidos, totalRevisados, totalPendientes, porcentaje);
    });
  }

  private BigDecimal valorMonetario(BigDecimal valor) {
    return valor != null ? valor : BigDecimal.ZERO;
  }
}
