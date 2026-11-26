package com.isil.edu.pe.spedidos.client.reportes.dto;

public record EstadisticasRevisionesResponse(
    long totalPedidos,
    long totalRevisados,
    long totalPendientes,
    double porcentajeRevisado
) { }
