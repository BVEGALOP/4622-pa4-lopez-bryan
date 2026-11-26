package com.isil.edu.pe.pedidos.reportes.service.domain;

public record EstadisticasRevisiones(
    long totalPedidos,
    long totalRevisados,
    long totalPendientes,
    double porcentajeRevisado
) { }
