package com.isil.edu.pe.pedidos.reportes.controller.dto;

import com.isil.edu.pe.pedidos.reportes.service.domain.EstadisticasRevisiones;

public record EstadisticasRevisionesDto(
    long totalPedidos,
    long totalRevisados,
    long totalPendientes,
    double porcentajeRevisado
) {
  public static EstadisticasRevisionesDto from(EstadisticasRevisiones domain) {
    return new EstadisticasRevisionesDto(
        domain.totalPedidos(),
        domain.totalRevisados(),
        domain.totalPendientes(),
        domain.porcentajeRevisado()
    );
  }
}
