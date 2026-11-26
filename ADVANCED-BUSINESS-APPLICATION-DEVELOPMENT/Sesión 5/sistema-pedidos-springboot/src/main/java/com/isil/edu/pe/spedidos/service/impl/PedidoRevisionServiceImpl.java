package com.isil.edu.pe.spedidos.service.impl;

import com.isil.edu.pe.spedidos.exception.PedidoException;
import com.isil.edu.pe.spedidos.repository.PedidoRevisionJdbcRepository;
import com.isil.edu.pe.spedidos.service.PedidoRevisionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PedidoRevisionServiceImpl implements PedidoRevisionService {

  private final PedidoRevisionJdbcRepository revisionRepository;
  private final TransactionTemplate transactionTemplate;

  public PedidoRevisionServiceImpl(PedidoRevisionJdbcRepository revisionRepository,
      TransactionTemplate transactionTemplate) {
    this.revisionRepository = revisionRepository;
    this.transactionTemplate = transactionTemplate;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public void registrarRevision(long pedidoId, String observacion) {
    validarDatos(pedidoId, observacion);

    if (!revisionRepository.existePorId(pedidoId)) {
      throw new PedidoException("No se encontró el pedido con ID: " + pedidoId);
    }

    if (revisionRepository.estaRevisado(pedidoId)) {
      throw new PedidoException("El pedido con ID " + pedidoId + " ya ha sido revisado anteriormente.");
    }

    int filasPedido = revisionRepository.marcarComoRevisado(pedidoId);
    if (filasPedido != 1) {
      throw new PedidoException("No fue posible actualizar el estado de revisión del pedido #" + pedidoId);
    }

    int filasRevision = revisionRepository.insertarRevision(pedidoId, observacion.trim());
    if (filasRevision != 1) {
      throw new PedidoException("No fue posible registrar la trazabilidad de revisión del pedido #" + pedidoId);
    }
  }

  @Override
  public boolean registrarRevisionProgramatica(long pedidoId, String observacion) {
    validarDatos(pedidoId, observacion);

    if (!revisionRepository.existePorId(pedidoId)) {
      throw new PedidoException("No se encontró el pedido con ID: " + pedidoId);
    }

    if (revisionRepository.estaRevisado(pedidoId)) {
      throw new PedidoException("El pedido con ID " + pedidoId + " ya ha sido revisado anteriormente.");
    }

    Boolean resultado = transactionTemplate.execute(status -> {
      int filasPedido = revisionRepository.marcarComoRevisado(pedidoId);
      if (filasPedido != 1) {
        status.setRollbackOnly();
        return false;
      }

      int filasRevision = revisionRepository.insertarRevision(pedidoId, observacion.trim());
      if (filasRevision != 1) {
        status.setRollbackOnly();
        return false;
      }

      return true;
    });

    return Boolean.TRUE.equals(resultado);
  }

  private void validarDatos(long pedidoId, String observacion) {
    if (pedidoId <= 0) {
      throw new PedidoException("El ID del pedido debe ser mayor a cero.");
    }
    if (observacion == null || observacion.trim().isEmpty()) {
      throw new PedidoException("La observación no puede estar vacía.");
    }
  }
}
