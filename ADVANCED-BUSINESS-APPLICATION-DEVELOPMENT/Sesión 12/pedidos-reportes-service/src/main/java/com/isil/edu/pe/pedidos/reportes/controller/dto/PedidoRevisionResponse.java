package com.isil.edu.pe.pedidos.reportes.controller.dto;

import com.isil.edu.pe.pedidos.reportes.service.domain.PedidoRevision;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoRevisionResponse(
    Long id,
    String cliente,
    String productoCodigo,
    String productoNombre,
    BigDecimal precioUnitario,
    int cantidad,
    BigDecimal total,
    LocalDateTime fecha,
    boolean revisado,
    String observacion,
    LocalDateTime fechaRevision
) {
  public static PedidoRevisionResponse from(PedidoRevision domain) {
    return new PedidoRevisionResponse(
        domain.id(),
        domain.cliente(),
        domain.productoCodigo(),
        domain.productoNombre(),
        domain.precioUnitario(),
        domain.cantidad(),
        domain.total(),
        domain.fecha(),
        domain.revisado(),
        domain.observacion(),
        domain.fechaRevision()
    );
  }
}
